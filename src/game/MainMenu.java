package game;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.File;


 //MainMenu — the opening screen for Cat Kingdom Requiem.

 //Shown:
 //  - At game launch (before anything else).
 //  - When the player clicks "Return to Main Menu" on the StatsScreen.//
 //Buttons:
 //  ▶️ Play Game     — starts a brand-new game (story → instructions → gameplay)
 //  ↺ Resume Game   — loads savegame.txt and resumes from the saved state
 //                    (greyed out / disabled if no save file exists)
 //  ⚙ Settings      — opens a simple volume / mute settings dialog
 //  ✕ Quit Game     — exits the application

 //The menu is a non-decorated JFrame so it can act as the primary window.
 //When the player starts or resumes a game, this frame is hidden (not //disposed) so it can be reshown when the player returns from StatsScreen.

public class MainMenu extends JFrame {

    //  Palette (matches game HUD)
    private static final Color BG_DEEP       = new Color(10,   6,  26);
    private static final Color BG_MID        = new Color(22,  14,  52);
    private static final Color BORDER_COL    = new Color(160,   0, 190);
    private static final Color ACCENT_GOLD   = new Color(255, 210,  55);
    private static final Color ACCENT_PURPLE = new Color(180,   0, 200);
    private static final Color BTN_IDLE      = new Color(38,  28,  70);
    private static final Color BTN_HOVER     = new Color(70,  40, 120);
    private static final Color TEXT_BRIGHT   = new Color(235, 225, 255);
    private static final Color TEXT_DIM      = new Color(160, 145, 200);

    private static final int W = 520;
    private static final int H = 560;

    /// State shared with Game
    //Set by Game so the menu can re-apply volume when reshown
    private int  currentVolume = 70;
    private boolean currentMuted = false;

    //  Callbacks set by Game
    private Runnable onPlayNew   = null;
    private Runnable onResume    = null;
    private Runnable onQuit      = null;

    // The "Resume" button — disabled when no save file is present.
    private JButton resumeBtn;



    public MainMenu() {
        super("Cat Kingdom Requiem");
        setUndecorated(true);
        setSize(W, H);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = buildRoot();
        add(root);
    }


    //  CALLBACKS — set by Game before setVisible(true)


    public void setOnPlayNew(Runnable r)  { onPlayNew  = r; }
    public void setOnResume(Runnable r)   { onResume   = r; }
    public void setOnQuit(Runnable r)     { onQuit     = r; }

    //Refresh the "Resume" button enabled state.
     //Call this whenever savegame.txt may have been created or deleted.

    public void refreshResumeState() {
        if (resumeBtn != null) {
            boolean hasSave = new File("savegame.txt").exists();
            resumeBtn.setEnabled(hasSave);
            resumeBtn.setToolTipText(hasSave ? null : "No save file found");
        }
    }

    //Update stored volume/mute so the Settings dialog opens at current values.
    public void syncAudioState(int volume, boolean muted) {
        currentVolume = volume;
        currentMuted  = muted;
    }


    //  BUILD UI


    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                // Deep background
                g2.setColor(BG_DEEP);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Radial purple glow from centre-top
                RadialGradientPaint glow = new RadialGradientPaint(
                        getWidth() / 2f, 60,
                        getWidth() * 0.8f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(120, 0, 160, 60),
                                new Color(10, 6, 26, 0)});
                g2.setPaint(glow);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Subtle star-field dots
                g2.setColor(new Color(255, 255, 255, 30));
                long seed = 42;
                for (int i = 0; i < 80; i++) {
                    seed = seed * 1664525L + 1013904223L;
                    int sx = (int) Math.abs(seed % getWidth());
                    seed = seed * 1664525L + 1013904223L;
                    int sy = (int) Math.abs(seed % getHeight());
                    int sr = (i % 3 == 0) ? 2 : 1;
                    g2.fillOval(sx, sy, sr, sr);
                }
            }
        };
        root.setOpaque(false);
        root.setBorder(BorderFactory.createLineBorder(BORDER_COL, 2));

        root.add(buildTitle(),   BorderLayout.NORTH);
        root.add(buildButtons(), BorderLayout.CENTER);
        root.add(buildTagline(), BorderLayout.SOUTH);

        return root;
    }

    //  Title block
    private JPanel buildTitle() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(35, 10, 70),
                        getWidth(), 0, new Color(70, 0, 110));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 20, 20, 20));

        // Cat emoji crown
        JLabel crown = new JLabel("👑", SwingConstants.CENTER);
        crown.setFont(new Font("Dialog", Font.PLAIN, 38));
        crown.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Main title
        JLabel title = new JLabel("Cat Kingdom Requiem");
        title.setFont(new Font("Serif", Font.BOLD | Font.ITALIC, 30));
        title.setForeground(ACCENT_GOLD);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Thin gold underline
        JPanel line = new JPanel();
        line.setBackground(ACCENT_GOLD);
        line.setMaximumSize(new Dimension(260, 2));
        line.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Subtitle
        JLabel sub = new JLabel("A Tale of Whiskers & Vengeance");
        sub.setFont(new Font("Serif", Font.ITALIC, 14));
        sub.setForeground(TEXT_DIM);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(crown);
        panel.add(Box.createVerticalStrut(6));
        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(line);
        panel.add(Box.createVerticalStrut(8));
        panel.add(sub);

        // Bottom separator
        JPanel sep = new JPanel();
        sep.setBackground(BORDER_COL);
        sep.setPreferredSize(new Dimension(0, 2));
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(panel, BorderLayout.CENTER);
        wrapper.add(sep,   BorderLayout.SOUTH);
        return wrapper;
    }

    //  Button column
    private JPanel buildButtons() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 60, 20, 60));

        boolean hasSave = new File("savegame.txt").exists();

        JButton playBtn     = menuButton("▶️   Play Game",    new Color( 80, 220, 120));
        resumeBtn           = menuButton("↺   Resume Game",  new Color( 80, 200, 255));
        JButton settingsBtn = menuButton("⚙   Volume",     new Color(255, 200,  50));
        JButton quitBtn     = menuButton("✕   Quit Game",    new Color(255,  80,  80));

        resumeBtn.setEnabled(hasSave);
        if (!hasSave) resumeBtn.setToolTipText("No save file found");

        playBtn.addActionListener(e -> {
            if (onPlayNew != null) onPlayNew.run();
        });
        resumeBtn.addActionListener(e -> {
            if (onResume != null) onResume.run();
        });
        settingsBtn.addActionListener(e -> openSettingsDialog());
        quitBtn.addActionListener(e -> {
            if (onQuit != null) onQuit.run();
            else System.exit(0);
        });

        panel.add(playBtn);
        panel.add(Box.createVerticalStrut(12));
        panel.add(resumeBtn);
        panel.add(Box.createVerticalStrut(12));
        panel.add(settingsBtn);
        panel.add(Box.createVerticalStrut(12));
        panel.add(quitBtn);

        return panel;
    }

    //  Tagline footer
    private JPanel buildTagline() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0,
                new Color(60, 40, 100)));

        JLabel lbl = new JLabel("🐾  Avenge your kingdom. Defeat the Rat King.  🐾");
        lbl.setFont(new Font("Serif", Font.ITALIC, 12));
        lbl.setForeground(TEXT_DIM);
        panel.add(lbl);
        return panel;
    }


    //  SETTINGS DIALOG


    private void openSettingsDialog() {
        JDialog dlg = new JDialog(this, "Settings", true);
        dlg.setUndecorated(true);
        dlg.setSize(340, 220);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(BG_MID);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        root.setOpaque(false);
        root.setBorder(BorderFactory.createLineBorder(BORDER_COL, 2));

        // Title
        JLabel title = new JLabel("⚙  Settings", SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, 16));
        title.setForeground(ACCENT_GOLD);
        title.setBorder(BorderFactory.createEmptyBorder(14, 0, 10, 0));

        // Volume slider
        JPanel sliderPanel = new JPanel(new BorderLayout(10, 0));
        sliderPanel.setOpaque(false);
        sliderPanel.setBorder(BorderFactory.createEmptyBorder(0, 24, 10, 24));

        JLabel volLbl = new JLabel("Volume:");
        volLbl.setForeground(TEXT_BRIGHT);
        volLbl.setFont(new Font("Calibri", Font.PLAIN, 13));

        JSlider slider = new JSlider(0, 100, currentMuted ? 0 : currentVolume);
        slider.setOpaque(false);
        slider.setForeground(ACCENT_PURPLE);

        JLabel valLbl = new JLabel(String.valueOf(currentMuted ? 0 : currentVolume));
        valLbl.setForeground(ACCENT_GOLD);
        valLbl.setFont(new Font("Calibri", Font.BOLD, 13));
        valLbl.setPreferredSize(new Dimension(30, 20));

        slider.addChangeListener(e -> {
            int v = slider.getValue();
            valLbl.setText(String.valueOf(v));
            currentVolume = v;
            currentMuted  = (v == 0);
        });

        sliderPanel.add(volLbl,  BorderLayout.WEST);
        sliderPanel.add(slider,  BorderLayout.CENTER);
        sliderPanel.add(valLbl,  BorderLayout.EAST);

        // Close button
        JButton closeBtn = smallButton("Close", BORDER_COL);
        closeBtn.addActionListener(e -> dlg.dispose());
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnRow.setOpaque(false);
        btnRow.add(closeBtn);

        root.add(title,       BorderLayout.NORTH);
        root.add(sliderPanel, BorderLayout.CENTER);
        root.add(btnRow,      BorderLayout.SOUTH);

        dlg.add(root);
        dlg.setVisible(true);
    }


    //  COMPONENT FACTORIES

    private JButton menuButton(String label, Color accent) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                if (!isEnabled()) {
                    g2.setColor(new Color(40, 30, 60));
                } else {
                    g2.setColor(getModel().isRollover() ? BTN_HOVER : BTN_IDLE);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

                // Left accent stripe
                if (isEnabled()) {
                    g2.setColor(getModel().isRollover() ? accent : accent.darker());
                } else {
                    g2.setColor(new Color(60, 50, 80));
                }
                g2.fillRoundRect(0, 0, 5, getHeight(), 4, 4);

                // Border
                g2.setColor(isEnabled()
                        ? (getModel().isRollover() ? accent : accent.darker())
                        : new Color(60, 50, 80));
                g2.setStroke(new BasicStroke(1.3f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Calibri", Font.BOLD, 16));
        btn.setForeground(TEXT_BRIGHT);
        btn.setDisabledIcon(null);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        btn.setPreferredSize(new Dimension(380, 50));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton smallButton(String label, Color bg) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? bg.brighter() : bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Calibri", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setPreferredSize(new Dimension(110, 34));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }


    //  VOLUME GETTERS (for Game to sync after settings changes

    public int     getMenuVolume() { return currentVolume; }
    public boolean getMenuMuted()  { return currentMuted; }
}