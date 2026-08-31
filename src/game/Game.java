package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

// Main Game class
// Launch flow:
//   main() > MainMenu shown
//      > Play Game > showWelcomePopup() > showInstructionsPopup() > startGame()
//      > Resume Game > loadGameFromSave() > startGame() (skips story)
//      > Settings handled inside MainMenu
//      > Quit > System.exit(0)
//
// End-of-game flow:
//   endSession() > StatsScreen (with callback to return to menu)
//   Returning to menu discards the Game instance and rebuilds fresh
//
// Level transitions:
//   Levels  >2 and  >3 use a zoom animation
//   Level 3 ending triggers showVictoryScreen() directly

public class Game {


    // CORE GAME OBJECTS

    private World world;          // Box2D physics world
    private Player player;        // The controllable cat knight
    private GameFrame view;       // The visual renderer for the world
    private JFrame mainFrame;     // The main game window

    // INPUT HANDLING

    private Set<Integer> pressedKeys = new HashSet<>();
    // Tracks which keys are currently held down for smooth movement

    // GAME LOOP TIMER

    private Timer gameTimer;
    // Fires every frame to update physics, movement, and game logic

    // PLAYER HEALTH SYSTEM


    private int playerHealth = 100;     // Current health
    private int maxHealth    = 100;     // Maximum health
    private HealthBar healthBar;        // UI element drawn in GameView

    private static final int  HEALTH_DRAIN_RATE     = 3;     // Health lost per interval
    private static final long HEALTH_DRAIN_INTERVAL = 5000;  // Interval in ms
    private long lastHealthDrainTime = 0;                    // Tracks last drain tick

    // LEVEL MANAGEMENT

    private Level currentLevel;         // Active level object
    private int   currentLevelNumber = 1;
    private int   foodCollected      = 0;  // Total fish collected across all levels
    private int   caughtRats         = 0;  // Total rats caught (used in Level 2/3)

    // Builders for ground/platform generation
    private GroundBuilder  groundBuilder;
    private PlatformBuilder platformBuilder;

    // PAUSE / SETTINGS STATE

    private boolean paused = false;     // Whether the game is paused
    private boolean muted  = false;     // Whether audio is muted
    private int volume = 70;            // Current volume percentage
    private static final int VOLUME_STEP = 10;

    private BackgroundMusic activeMusic = null;  // Currently playing track

    private long pauseStartTime    = 0;  // When the pause began
    private long totalPausedMillis = 0;  // Total time paused (affects timers)
    private boolean justResumed    = false;

    private long frozenTimerSeconds = -1; // For freeze effects (if used)

    //LEVEL TRANSITION ZOOM EFFECT


    private LevelTransitionZoom levelTransitionZoom;  // Handles zoom animation
    private boolean transitioning = false;            // True while zooming
    private Timer zoomTickTimer;                      // Updates zoom each frame

    // MAIN MENU REFERENCE

    private final MainMenu mainMenu;
    // Stored so the game can sync audio settings and refresh the Resume button
    // CONSTRUCTOR — called by MainMenu when starting or resuming a game

    public Game(MainMenu mainMenu) {
        this.mainMenu = mainMenu;

        // Inherit volume/mute settings chosen in the main menu
        this.volume = mainMenu.getMenuVolume();
        this.muted  = mainMenu.getMenuMuted();

        // Create the physics world and the player
        world  = new World();
        player = new Player(world, new Vec2(0f, -5f));  // Spawn slightly above ground

        // Create the main game window and attach the GameView renderer
        mainFrame = new JFrame("Cat Kingdom Requiem");
        view = new GameView(world, 900, 800, this);
        mainFrame.add(view);

        // Prevent accidental closing — route through exitGame() instead
        mainFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        mainFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) { exitGame(); }
        });

        mainFrame.setLocationByPlatform(true);
        mainFrame.setResizable(false);
        mainFrame.pack();
        mainFrame.setVisible(true);

        // Create the health bar UI element
        healthBar = new HealthBar(10, 10, 200, 50, maxHealth);
        lastHealthDrainTime = System.currentTimeMillis();

        // Create the zoom transition system for level changes
        levelTransitionZoom = new LevelTransitionZoom((city.cs.engine.WorldView) view);

        // Timer that updates the zoom animation every ~16ms (≈60 FPS)
        zoomTickTimer = new Timer(16, e -> {
            levelTransitionZoom.update();
            view.repaint();
        });
        zoomTickTimer.start();

        // Debug viewer (shows hitboxes and physics bodies)
        new DebugViewer(world, 500, 500);
    }


//Game hides it on start and reshows it on return-to-menu.

    //  ENTRY POINTS called by MainMenu

    //NEW GAME — show story > instructions > start.
    //Hides the main menu first.

    public void beginNewGame() {
        mainMenu.setVisible(false);
        showWelcomePopup(mainFrame);
    }

    //RESUME GAME — read savegame.txt, restore state, start immediately.
    //Skips story and instructions popups.

    public void beginResumedGame() {
        mainMenu.setVisible(false);
        if (loadGameFromSave()) {
            world.start();
            setupKeyboardControls(mainFrame);
            startGameLoop();
        } else {
            // Save file missing or corrupt — fall back to new game
            JOptionPane.showMessageDialog(mainFrame,
                    "Could not load save file. Starting a new game.",
                    "Resume Failed", JOptionPane.WARNING_MESSAGE);
            showWelcomePopup(mainFrame);
        }
    }


    //  SAVE / LOAD

    public void saveGame() {
        String saveData =
                "level="  + currentLevelNumber + "\n" +
                        "health=" + playerHealth        + "\n" +
                        "food="   + foodCollected       + "\n" +
                        "rats="   + caughtRats          + "\n" +
                        "volume=" + volume              + "\n" +
                        "muted="  + muted               + "\n";

        try (PrintWriter pw = new PrintWriter(new FileWriter("savegame.txt"))) {
            pw.print(saveData);
            System.out.println("[Save] Game saved:\n" + saveData);
        } catch (IOException ex) {
            System.err.println("[Save] Failed: " + ex.getMessage());
        }

        ((GameView) view).showSaveConfirmation();
        // Keep the main menu resume button in sync
        mainMenu.refreshResumeState();
        view.repaint();
    }

    //Reads savegame.txt and restores game state.
    //return true if load succeeded, false if file missing or unreadable.

    private boolean loadGameFromSave() {
        File f = new File("savegame.txt");
        if (!f.exists()) return false;

        Properties props = new Properties();
        try (InputStream is = new FileInputStream(f)) {
            props.load(is);
        } catch (IOException ex) {
            System.err.println("[Load] Failed: " + ex.getMessage());
            return false;
        }

        currentLevelNumber = getInt(props, "level",  1);
        playerHealth       = getInt(props, "health", 100);
        foodCollected      = getInt(props, "food",   0);
        caughtRats         = getInt(props, "rats",   0);
        volume             = getInt(props, "volume", 70);
        muted              = Boolean.parseBoolean(props.getProperty("muted", "false"));

        //Clamp health to valid range
        playerHealth = Math.max(1, Math.min(maxHealth, playerHealth));

        healthBar = new HealthBar(10, 10, 200, 50, maxHealth);
        healthBar.setCurrentHealth(playerHealth);

        //Build the saved level
        loadLevel(currentLevelNumber);

        System.out.println("[Load] Resumed from level " + currentLevelNumber
                + ", health=" + playerHealth);
        return true;
    }

    private int getInt(Properties p, String key, int def) {
        try {
            String v = p.getProperty(key);
            return v == null ? def : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) { return def; }
    }

    //  LEVEL TRANSITION ZOOM

    public LevelTransitionZoom getLevelTransitionZoom() { return levelTransitionZoom; }

    private void triggerLevelTransition() {
        transitioning = true;
        final int nextLevel = currentLevelNumber + 1;

        if (gameTimer != null) gameTimer.stop();
        world.stop();

        Vec2 playerPos = player.getPosition();
        System.out.println("[Zoom] Level " + currentLevelNumber
                + " complete — zooming in on player at " + playerPos);

        levelTransitionZoom.startZoomIn(playerPos, () -> {
            System.out.println("[Zoom] Zoom-in complete — loading level " + nextLevel);

            world.start();
            loadLevel(nextLevel);
            world.stop();

            // Camera target for zoom-out — always the centre of the world,
            // which is where loadLevel just placed the player.
            final Vec2 CENTRE_SPAWN = new Vec2(0f, -5f);

            levelTransitionZoom.startZoomOut(CENTRE_SPAWN, () -> {
                System.out.println("[Zoom] Zoom-out complete — resuming gameplay");
                transitioning = false;
                justResumed   = true;
                world.start();
                if (gameTimer != null) gameTimer.start();
                Timer ft = new Timer(60, ev -> mainFrame.requestFocusInWindow());
                ft.setRepeats(false);
                ft.start();
            });
        });
    }

    //  PAUSE MENU API

    public void togglePauseMenu() {
        if (transitioning) return;
        if (paused) resumeGame();
        else        pauseGame();
    }

    public void pauseGame() {
        if (paused) return;
        paused = true;
        pauseStartTime = System.currentTimeMillis();
        if (gameTimer != null) gameTimer.stop();
        world.stop();

        if (currentLevel instanceof Level1)
            frozenTimerSeconds = ((Level1) currentLevel).getRemainingSeconds();
        else if (currentLevel instanceof Level2)
            frozenTimerSeconds = ((Level2) currentLevel).getRemainingSeconds();
        else
            frozenTimerSeconds = -1;

        view.repaint();
        System.out.println("[Menu] Paused. Timer frozen at: " + frozenTimerSeconds);
    }

    public void resumeGame() {
        if (!paused) return;
        totalPausedMillis += System.currentTimeMillis() - pauseStartTime;
        paused = false;
        justResumed = true;
        frozenTimerSeconds = -1;
        world.start();
        if (gameTimer != null) gameTimer.start();
        view.repaint();
        Timer ft = new Timer(60, e -> mainFrame.requestFocusInWindow());
        ft.setRepeats(false);
        ft.start();
        System.out.println("[Menu] Resumed.");
    }

    //  VOLUME / MUTE

    public void toggleMute() {
        muted = !muted;
        applyVolumeToMusic();
        view.repaint();
    }

    public void volumeUp() {
        volume = Math.min(100, volume + VOLUME_STEP);
        if (muted) muted = false;
        applyVolumeToMusic();
        view.repaint();
    }

    public void volumeDown() {
        volume = Math.max(0, volume - VOLUME_STEP);
        applyVolumeToMusic();
        view.repaint();
    }

    private void applyVolumeToMusic() {
        float level = muted ? 0f : volume / 100f;
        if (activeMusic != null)
            activeMusic.setVolume(level);
    }

    public void setActiveMusic(BackgroundMusic music) {
        // Stop the previous track before switching so old music never leaks
        if (activeMusic != null) {
            activeMusic.stop();
        }
        activeMusic = music;
        applyVolumeToMusic();
    }

    //  EXIT


    //"Exit Game" from the in-game pause menu > return to Main Menu.
    //Stops all timers, disposes the game window, resyncs menu state.

    public void exitGame() {
        stopAllTimers();
        returnToMainMenu();
    }

    //Shared helper: tear down this Game instance and reshow the MainMenu.
    private void returnToMainMenu() {
        mainFrame.dispose();
        mainMenu.syncAudioState(volume, muted);
        mainMenu.refreshResumeState();
        mainMenu.setVisible(true);
    }

    private void stopAllTimers() {
        if (gameTimer     != null) gameTimer.stop();
        if (zoomTickTimer != null) zoomTickTimer.stop();
        world.stop();
        // Stop background music so it does not keep playing after this
        // Game instance is discarded (e.g. return-to-menu or game-over).
        if (activeMusic != null) {
            activeMusic.stop();
            activeMusic = null;
        }
    }

    //  STATS VIEW (from pause menu)

    public void viewStats() {
        new StatsScreen(mainFrame, false);
    }

    //  GETTERS

    public boolean isPaused()              { return paused; }
    public boolean isMuted()               { return muted; }
    public int     getVolume()             { return volume; }
    public JFrame  getMainFrame()          { return mainFrame; }
    public long    getTotalPausedMillis()  { return totalPausedMillis; }
    public long    getFrozenTimerSeconds() { return frozenTimerSeconds; }
    public HealthBar   getHealthBar()      { return healthBar; }
    public int         getPlayerHealth()   { return playerHealth; }
    public Player      getPlayer()         { return player; }
    public DynamicBody getPlayerSprite()   { return player; }
    public GroundBuilder   getGroundBuilder()   { return groundBuilder; }
    public PlatformBuilder getPlatformBuilder() { return platformBuilder; }
    public int   getFoodCollected()        { return foodCollected; }
    public int   getCaughtRats()           { return caughtRats; }
    public Level getCurrentLevel()         { return currentLevel; }
    public int   getCurrentLevelNumber()   { return currentLevelNumber; }

    public void incrementFoodCollected() {
        foodCollected++;
        System.out.println("Food collected: " + foodCollected);
    }
    public void addCaughtRat() { caughtRats++; }
    public void useCaughtRat() { if (caughtRats > 0) caughtRats--; }

    //  WELCOME POPUP  (new game only)

    private void showWelcomePopup(JFrame parentFrame) {
        JDialog welcomeDialog = new JDialog(parentFrame, "Welcome", true);
        welcomeDialog.setSize(900, 800);
        welcomeDialog.setLocationRelativeTo(parentFrame);
        welcomeDialog.setResizable(false);
        welcomeDialog.setLayout(new BorderLayout(10, 10));

        JPanel titlePanel = new JPanel(new GridBagLayout());
        titlePanel.setBackground(new Color(203, 182, 244));
        titlePanel.setBorder(BorderFactory.createEmptyBorder(30, 20, 10, 20));

        JLabel titleLabel = new JLabel("Cat Kingdom Requiem", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Serif", Font.BOLD, 28));
        titleLabel.setForeground(new Color(60, 0, 100));
        titlePanel.add(titleLabel);

        JLabel subtitleLabel = new JLabel(
                "A game of wits, whiskers and always landing on your feet!",
                SwingConstants.CENTER);
        subtitleLabel.setFont(new Font("Serif", Font.ITALIC, 14));
        subtitleLabel.setForeground(Color.BLACK);
        JPanel subtitlePanel = new JPanel();
        subtitlePanel.setBackground(new Color(203, 182, 244));
        subtitlePanel.add(subtitleLabel);

        String storyText = """
            Long ago a Cat monarch angered the forsaken Rat king. The Rat king, in his fury, wiped out all the cats on your land, leaving one lone knight to bear the pain.\s
           \s
            You, the sole survivor, must avenge your monarch, your loved ones, and your species by defeating the Rat King and fulfilling your destiny as the harbinger of justice.
           \s
            Using the skills you've been taught from kitten age, fight, jump, evade the rats' minions, and use the special art of Clawkawndo to use the small rats as ammunition against the Rat king!
           \s
            Don't forget to watch your health and always remember to eat a tasty fish snack to restore your health.
           \s
            Good luck!
           \s""";

        JTextArea storyArea = new JTextArea(storyText);
        storyArea.setFont(new Font("Serif", Font.PLAIN, 16));
        storyArea.setForeground(Color.BLACK);
        storyArea.setOpaque(false);
        storyArea.setFocusable(false);
        storyArea.setLineWrap(true);
        storyArea.setWrapStyleWord(true);
        storyArea.setBorder(BorderFactory.createEmptyBorder(10, 40, 10, 40));

        storyArea.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel storyPanel = new JPanel();
        storyPanel.setBackground(new Color(203, 182, 244));
        storyPanel.setLayout(new BorderLayout());
        storyPanel.add(storyArea, BorderLayout.CENTER);
        storyPanel.setBorder(BorderFactory.createEmptyBorder(0, 80, 0, 80));


        JPanel topPanel = new JPanel();
        topPanel.setBackground(new Color(203, 182, 244));
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

    // Add spacing and alignment
        titlePanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitlePanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        storyPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        storyArea.setAlignmentX(Component.CENTER_ALIGNMENT);
        storyArea.setBorder(BorderFactory.createEmptyBorder(20, 80, 20, 80));

    // Add components with nice spacing
        topPanel.add(titlePanel);
        topPanel.add(Box.createVerticalStrut(10));   // small gap
        topPanel.add(subtitlePanel);
        topPanel.add(Box.createVerticalStrut(20));   // bigger gap before story
        topPanel.add(storyPanel);


        JButton instructionsBtn = new JButton("Click here for instructions");
        instructionsBtn.setFont(new Font("Calibri", Font.BOLD, 30));
        instructionsBtn.setForeground(Color.WHITE);
        instructionsBtn.setBackground(new Color(180, 0, 200));
        instructionsBtn.setFocusPainted(false);
        instructionsBtn.setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 24));
        instructionsBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        Timer flashTimer = new Timer(500, null);
        flashTimer.addActionListener(e -> instructionsBtn.setBackground(
                instructionsBtn.getBackground().equals(new Color(180, 0, 200))
                        ? new Color(80, 0, 100) : new Color(180, 0, 200)));
        flashTimer.start();

        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(new Color(203, 182, 244));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 25, 20));
        buttonPanel.add(instructionsBtn);

        welcomeDialog.add(topPanel,    BorderLayout.CENTER);
        welcomeDialog.add(buttonPanel, BorderLayout.SOUTH);

        instructionsBtn.addActionListener(e -> {
            flashTimer.stop();
            welcomeDialog.dispose();
            showInstructionsPopup(parentFrame);
        });

        welcomeDialog.setVisible(true);
    }

    private void showInstructionsPopup(JFrame parentFrame) {
        JDialog dialog = new JDialog(parentFrame, "Instructions", true);
        dialog.setSize(900, 800);
        dialog.setLocationRelativeTo(parentFrame);
        dialog.setResizable(false);
        dialog.setLayout(new BorderLayout());

        //Title
        JLabel title = new JLabel("Instructions", SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, 32));
        title.setForeground(new Color(255, 230, 255));

        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(new Color(67, 55, 92));
        titlePanel.setBorder(BorderFactory.createEmptyBorder(30, 20, 10, 20));
        titlePanel.add(title);

        // Accent underline
        JPanel underline = new JPanel();
        underline.setPreferredSize(new Dimension(200, 3));
        underline.setBackground(new Color(176, 144, 230));
        titlePanel.add(underline);

        //INSTRUCTIONS TEXT
        String text =
                "Controls:\n\n" +
                        "  ➤ Arrow Right / Left  — Move Left and Right\n" +
                        "  ➤ Arrow Up            — Jump Up\n" +
                        "  ➤ Arrow Down          — Attack / Catch rat / Throw rat\n" +
                        "  ➤ Escape              — Open/close pause menu\n\n" +
                        "Tips:\n" +
                        "  • Collect fish to restore health — your health drains over time.\n" +
                        "  • In Level 2, catch small rats using your attack to carry them into Level 3.\n" +
                        "  • Use the ⚙ icon (top-right) to access the pause menu.\n" +
                        "  • Save your progress from the pause menu.\n";

        JTextArea area = new JTextArea(text);
        area.setFont(new Font("Calibri", Font.PLAIN, 20));
        area.setForeground(new Color(240, 230, 255));
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        JPanel textCard = new JPanel();
        textCard.setLayout(new BorderLayout());
        textCard.setBackground(new Color(67, 55, 92));
        textCard.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));
        textCard.add(area, BorderLayout.CENTER);

        //BEGIN BUTTON
        JButton begin = new JButton("Click here to begin");
        begin.setFont(new Font("Calibri", Font.BOLD, 18));
        begin.setForeground(Color.WHITE);
        begin.setBackground(new Color(0, 160, 60));
        begin.setFocusPainted(false);
        begin.setBorder(BorderFactory.createEmptyBorder(14, 28, 14, 28));
        begin.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Glow animation
        Timer flash = new Timer(500, e -> {
            Color c = begin.getBackground();
            begin.setBackground(c.equals(new Color(0,160,60)) ? new Color(0,100,40) : new Color(0,160,60));
        });
        flash.start();

        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(new Color(30, 20, 40));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 40, 20));
        buttonPanel.add(begin);

        begin.addActionListener(e -> {
            flash.stop();
            dialog.dispose();
            startGame();
        });

        dialog.add(titlePanel, BorderLayout.NORTH);
        dialog.add(textCard, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }


    //  GAME START

    private void startGame() {
        world.start();
        setupKeyboardControls(mainFrame);
        loadLevel(1);
        startGameLoop();
    }

    //  LEVEL MANAGEMENT


    private void loadLevel(int levelNumber) {
        if (currentLevel != null) currentLevel.cleanup();

        totalPausedMillis  = 0;
        pauseStartTime     = 0;
        frozenTimerSeconds = -1;
        currentLevelNumber = levelNumber;

        switch (levelNumber) {
            case 1 -> {
                currentLevel = new Level1(world, this);
                ((GameView) view).setBackground("data/GIFS AND SPRITES/level1.gif");
            }
            case 2 -> {
                currentLevel = new Level2(world, this);
                ((GameView) view).setBackground("data/GIFS AND SPRITES/level2.gif");
            }
            case 3 -> {
                currentLevel = new Level3(world, this);
                ((GameView) view).setBackground("data/GIFS AND SPRITES/level3.gif");
            }
            default -> { /* handled by caller */ }
        }

        if (currentLevel != null) currentLevel.start();

        // Always centre the player after every level load — covers new game,
        // resume-from-save, and zoom transitions.  Any setPosition() calls
        // inside a level's start() that offset the player are intentionally
        // overridden here so the camera is always correctly centred.
        player.setPosition(new Vec2(0f, -5f));
        player.setLinearVelocity(new Vec2(0f, 0f));

        pressedKeys.clear();
    }

    //  INPUT

    private void setupKeyboardControls(JFrame frame) {
        frame.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) { togglePauseMenu(); return; }
                if (paused || transitioning) return;
                pressedKeys.add(e.getKeyCode());
                if (e.getKeyCode() == KeyEvent.VK_UP)   player.jump();
                if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    player.playAttackAnimation(muted);
                    performLevelAttack();
                }
            }
            @Override
            public void keyReleased(KeyEvent e) { pressedKeys.remove(e.getKeyCode()); }
        });

        frame.setFocusable(true);
        Timer ft = new Timer(100, e -> frame.requestFocusInWindow());
        ft.setRepeats(false);
        ft.start();
    }

    private void performLevelAttack() {
        if (currentLevel instanceof Level2) ((Level2) currentLevel).performAttack();
        else if (currentLevel instanceof Level3) ((Level3) currentLevel).performAttack();
    }

    //  GAME LOOP

    private void startGameLoop() {
        gameTimer = new Timer(16, e -> updateGame());
        gameTimer.start();
    }

    private void updateGame() {
        if (paused || transitioning) return;

        if (pressedKeys.contains(KeyEvent.VK_RIGHT))      player.moveRight();
        else if (pressedKeys.contains(KeyEvent.VK_LEFT))  player.moveLeft();
        else                                               player.stopHorizontalMovement();

        player.enforceBoundaries();
        player.updateAttackAnimation();
        updateHealthDrain();

        if (currentLevel != null) {
            currentLevel.update();

            if (!justResumed && currentLevel.isComplete() && !transitioning) {
                // Level 3 ends > victory (no zoom)
                if (currentLevelNumber == 3) {
                    showVictoryScreen();
                } else {
                    triggerLevelTransition();
                }
            }
            justResumed = false;
        }

        view.repaint();
    }

    //  HEALTH

    private void updateHealthDrain() {
        long now = System.currentTimeMillis();
        if (now - lastHealthDrainTime >= HEALTH_DRAIN_INTERVAL) {
            playerHealth -= HEALTH_DRAIN_RATE;
            if (playerHealth <= 0) { playerHealth = 0; gameOver(); }
            healthBar.setCurrentHealth(playerHealth);
            lastHealthDrainTime = now;
        }
    }

    public void damagePlayer(int amount) {
        playerHealth = Math.max(0, playerHealth - amount);
        healthBar.setCurrentHealth(playerHealth);
        if (currentLevel instanceof Level2) ((Level2) currentLevel).startFlash();
        else if (currentLevel instanceof Level3) ((Level3) currentLevel).startFlash();
        if (playerHealth <= 0) gameOver();
    }

    public void healPlayer(int amount) {
        playerHealth = Math.min(maxHealth, playerHealth + amount);
        healthBar.setCurrentHealth(playerHealth);
    }

    //  GAME OVER / VICTORY

    private void endSession(boolean won) {
        stopAllTimers();

        StatsTracker.recordSession(new StatsTracker.Session(
                foodCollected, caughtRats, playerHealth, currentLevelNumber, won));

        Runnable returnToMenu = this::returnToMainMenu;

        // StatsScreen is modal — blocks here until the player clicks the button
        new StatsScreen(mainFrame, won, returnToMenu);
    }

    private void gameOver() {
        System.out.println("GAME OVER!");
        endSession(false);
    }

    private void showVictoryScreen() {
        System.out.println("VICTORY!");
        endSession(true);
    }


    //  PROJECTILE HELPER


    static class Projectile {
        float x, y, speed;
        Projectile(float x, float y, float speed) {
            this.x = x; this.y = y; this.speed = speed;
        }
    }


    //  MAIN — show MainMenu first; MainMenu drives everything else


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainMenu menu = new MainMenu();

            // ▶️ Play Game
            menu.setOnPlayNew(() -> {
                menu.setVisible(false);
                // Build a fresh Game, then show the story popup
                Game game = new Game(menu);
                // Re-show menu window for use as parent; game uses its own JFrame
                game.showWelcomePopup(game.mainFrame);
            });

            // ↺ Resume Game
            menu.setOnResume(() -> {
                Game game = new Game(menu);
                game.beginResumedGame();
            });

            // ✕ Quit
            menu.setOnQuit(() -> System.exit(0));

            menu.setVisible(true);
        });
    }
}