package game;

import city.cs.engine.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;


//GameView — visual rendering layer for Cat Kingdom Requiem
//Draws (in order):
//  1. Game world (background + physics bodies)  — via super.paintComponent()
//  2. HUD: health bar, timer, food/rat counters, Rat King XP bar, red flash
//  3. Gear icon — always visible top-right corner
//  4. Pause menu overlay — only when game.isPaused()
//  5. Level-transition zoom overlay — white flash driven by LevelTransitionZoo
//Timer freeze:
//  While paused, drawTimer() uses game.getFrozenTimerSeconds() instead of
//  calling getRemainingSeconds() on the level, so the countdown is visually
//  frozen at the value it had when the pause menu was opened
//Zoom transition:
//  GameView queries game.getLevelTransitionZoom().getOverlayAlpha() each frame.
//  When non-zero it paints a full-screen white rectangle at that alpha on top of
//  everything else, creating the "white flash" cut at the level boundary.

public class GameView extends GameFrame {

    //  Colour palette (menu)
    private static final Color COL_OVERLAY   = new Color(10,  8, 22, 210);
    private static final Color COL_PANEL     = new Color(22, 16, 48, 245);
    private static final Color COL_BORDER    = new Color(180, 0, 200);
    private static final Color COL_BTN_IDLE  = new Color(38, 28, 70);
    private static final Color COL_BTN_HOVER = new Color(180, 0, 200, 180);
    private static final Color COL_BTN_TXT   = new Color(230, 215, 255);
    private static final Color COL_ACCENT    = new Color(255, 210, 60);
    private static final Color COL_SAVE_OK   = new Color(60, 220, 120, 220);

    //  Gear icon
    private static final String GEAR_IMAGE_PATH = "data/settingsgearicon.png";
    private static final int GEAR_SIZE   = 36;
    private static final int GEAR_MARGIN = 10;
    private Rectangle gearRect;

    //the gear icon image, loaded once at construction. Null if file not found.
    private BufferedImage gearImage;

    //  Menu layout
    private static final int  MENU_W    = 320;
    private static final int  MENU_H    = 450;
    private static final int  BTN_H     = 44;
    private static final int  BTN_GAP   = 10;
    private static final int  BTN_X_PAD = 24;

    //Clickable regions for each menu button (rebuilt each paint).
    private final List<MenuButton> menuButtons = new ArrayList<>();

    //Index of the button the mouse is currently hovering over (-1 = none).
    private int hoveredBtn = -1;

    //  Save-game toast
    private boolean showSaveToast = false;
    private long    saveToastStart = 0;
    private static final long SAVE_TOAST_MS = 2000;

    //  Parent reference
    private final Game game;



    public GameView(World world, int width, int height, Game game) {
        super(world, width, height, "data/GIFS AND SPRITES/_ (1).gif");
        this.game = game;

        gearImage = loadImage(GEAR_IMAGE_PATH);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) { handleClick(e.getPoint()); }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) { updateHover(e.getPoint()); }
        });
    }

    private BufferedImage loadImage(String path) {
        try {
            URL url = getClass().getClassLoader().getResource(path);
            if (url != null) return ImageIO.read(url);
            java.io.File file = new java.io.File(path);
            if (file.exists()) return ImageIO.read(file);
            System.err.println("[GameView] Gear icon not found at: " + path);
        } catch (IOException ex) {
            System.err.println("[GameView] Failed to load gear icon: " + ex.getMessage());
        }
        return null;
    }


    //  PAINTING


    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        HealthBar healthBar = game.getHealthBar();
        if (healthBar != null) healthBar.draw(g2);

        Level level = game.getCurrentLevel();
        int levelNum = game.getCurrentLevelNumber();
        if      (level instanceof Level1) drawLevel1HUD(g2, (Level1) level);
        else if (level instanceof Level2) drawLevel2HUD(g2, (Level2) level);
        else if (level instanceof Level3) drawLevel3HUD(g2, (Level3) level);

        drawLevelBadge(g2, levelNum);
        drawGearIcon(g2);

        if (game.isPaused()) drawPauseMenu(g2);

        if (showSaveToast) {
            long elapsed = System.currentTimeMillis() - saveToastStart;
            if (elapsed < SAVE_TOAST_MS) drawSaveToast(g2, elapsed);
            else showSaveToast = false;
        }

        //  Level-transition zoom overlay (drawn last, on top of everything)
        drawZoomTransitionOverlay(g2);
    }


    //  ZOOM TRANSITION OVERLAY



     //Draws a full-screen white rectangle whose alpha is driven by
     //{@link LevelTransitionZoom#getOverlayAlpha()}.
     //Alpha 0   → invisible (normal gameplay)
    //Alpha 1   → fully opaque white (peak of the level-cut flash)
     //This is intentionally drawn AFTER the pause menu so that the flash
     //always covers the entire screen, including any HUD elements.

    private void drawZoomTransitionOverlay(Graphics2D g) {
        LevelTransitionZoom zoom = game.getLevelTransitionZoom();
        if (zoom == null) return;

        float alpha = zoom.getOverlayAlpha();
        if (alpha <= 0f) return;

        Composite prev = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                Math.min(1f, Math.max(0f, alpha))));
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setComposite(prev);
    }


    //  GEAR ICON


    private void drawGearIcon(Graphics2D g) {
        int x = getWidth() - GEAR_SIZE - GEAR_MARGIN;
        int y = GEAR_MARGIN;
        gearRect = new Rectangle(x, y, GEAR_SIZE, GEAR_SIZE);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (game.isPaused()) {
            g2.setColor(new Color(180, 0, 200, 100));
            g2.fillOval(x - 4, y - 4, GEAR_SIZE + 8, GEAR_SIZE + 8);
        }

        if (gearImage != null) {
            g2.drawImage(gearImage, x, y, GEAR_SIZE, GEAR_SIZE, null);
        } else {
            g2.setColor(new Color(160, 160, 180, 200));
            g2.fillRoundRect(x, y, GEAR_SIZE, GEAR_SIZE, 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Dialog", Font.PLAIN, 20));
            g2.drawString("⚙", x + 6, y + GEAR_SIZE - 7);
        }
        g2.dispose();
    }


    //  PAUSE MENU OVERLAY


    private void drawPauseMenu(Graphics2D g) {
        g.setColor(COL_OVERLAY);
        g.fillRect(0, 0, getWidth(), getHeight());

        int panelX = (getWidth()  - MENU_W) / 2;
        int panelY = (getHeight() - MENU_H) / 2;

        g.setColor(new Color(0, 0, 0, 120));
        g.fillRoundRect(panelX + 6, panelY + 6, MENU_W, MENU_H, 20, 20);

        g.setColor(COL_PANEL);
        g.fillRoundRect(panelX, panelY, MENU_W, MENU_H, 20, 20);

        g.setColor(COL_BORDER);
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(panelX, panelY, MENU_W, MENU_H, 20, 20);

        g.setFont(new Font("Serif", Font.BOLD | Font.ITALIC, 26));
        FontMetrics fm = g.getFontMetrics();
        String title = "GAME PAUSED";
        int titleX = panelX + (MENU_W - fm.stringWidth(title)) / 2;
        int titleY = panelY + 46;

        g.setColor(new Color(120, 80, 0, 140));
        g.drawString(title, titleX + 2, titleY + 2);
        g.setColor(COL_ACCENT);
        g.drawString(title, titleX, titleY);

        int divY = panelY + 58;
        GradientPaint grad  = new GradientPaint(panelX + 20, divY, new Color(180,0,200,0),
                panelX + MENU_W/2, divY, new Color(180,0,200,255));
        GradientPaint gradR = new GradientPaint(panelX + MENU_W/2, divY, new Color(180,0,200,255),
                panelX + MENU_W - 20, divY, new Color(180,0,200,0));
        g.setPaint(grad);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(panelX + 20, divY, panelX + MENU_W/2, divY);
        g.setPaint(gradR);
        g.drawLine(panelX + MENU_W/2, divY, panelX + MENU_W - 20, divY);

        drawVolumeBar(g, panelX + BTN_X_PAD, divY + 8, MENU_W - BTN_X_PAD * 2, 6);

        menuButtons.clear();
        buildMenuButtons(panelX, panelY);
        drawMenuButtons(g);

        g.setStroke(new BasicStroke(1f));
    }

    private void buildMenuButtons(int panelX, int panelY) {
        int btnW   = MENU_W - BTN_X_PAD * 2;
        int startY = panelY + 100;

        String muteLabel = game.isMuted() ? "🔇  Mute Off" : "🔊  Mute On";

        String[] labels = {
                muteLabel,
                "▲  Volume Up   (" + game.getVolume() + "%)",
                "▼  Volume Down",
                "▶️  Resume Game",
                "💾  Save Game",
                "✕  Exit Game"
        };

        Color[] accents = {
                new Color(255, 180,  50),   // mute
                new Color( 80, 200, 255),   // vol up
                new Color( 80, 200, 255),   // vol down
                new Color( 80, 220, 120),   // resume
                new Color(255, 220,  50),   // save
                new Color(255,  80,  80),   // exit
        };

        for (int i = 0; i < labels.length; i++) {
            int bx = panelX + BTN_X_PAD;
            int by = startY + i * (BTN_H + BTN_GAP);
            menuButtons.add(new MenuButton(
                    new Rectangle(bx, by, btnW, BTN_H),
                    labels[i], accents[i]));
        }
    }

    private void drawMenuButtons(Graphics2D g) {
        for (int i = 0; i < menuButtons.size(); i++) {
            MenuButton btn = menuButtons.get(i);
            boolean hov = (i == hoveredBtn);
            Rectangle r = btn.rect;

            g.setColor(hov ? btn.accent.darker() : COL_BTN_IDLE);
            g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);

            g.setColor(hov ? btn.accent : btn.accent.darker());
            g.fillRoundRect(r.x, r.y, 4, r.height, 4, 4);

            g.setColor(hov ? btn.accent : new Color(80, 60, 110));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);

            g.setFont(new Font("Calibri", Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            int ty = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
            g.setColor(hov ? Color.WHITE : COL_BTN_TXT);
            g.drawString(btn.label, r.x + 18, ty);
        }
    }

    private void drawVolumeBar(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(255, 255, 255, 30));
        g.fillRoundRect(x, y, w, h, h, h);
        int fillW = (int)(w * (game.isMuted() ? 0 : game.getVolume() / 100f));
        GradientPaint gp = new GradientPaint(x, y, new Color(80, 200, 255),
                x + w, y, new Color(180, 0, 200));
        g.setPaint(gp);
        g.fillRoundRect(x, y, fillW, h, h, h);

        g.setFont(new Font("Calibri", Font.PLAIN, 11));
        g.setColor(new Color(180, 170, 210));
        String label = game.isMuted() ? "MUTED" : "VOL " + game.getVolume() + "%";
        FontMetrics fm = g.getFontMetrics();
        int labelX = x + (w - fm.stringWidth(label)) / 2;
        int labelY = y + h + fm.getAscent() + 4;
        g.drawString(label, labelX, labelY);
    }


    //  SAVE TOAST


    public void showSaveConfirmation() {
        showSaveToast  = true;
        saveToastStart = System.currentTimeMillis();
    }

    private void drawSaveToast(Graphics2D g, long elapsed) {
        float alpha = elapsed > SAVE_TOAST_MS - 500
                ? (float)(SAVE_TOAST_MS - elapsed) / 500f : 1f;

        String text = "✓  Game Saved!";
        g.setFont(new Font("Calibri", Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text) + 28;
        int th = 36;
        int tx = (getWidth() - tw) / 2;
        int ty = getHeight() - 70;

        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(COL_SAVE_OK);
        g.fillRoundRect(tx, ty, tw, th, th, th);
        g.setColor(Color.WHITE);
        g.drawString(text, tx + 14, ty + (th + fm.getAscent() - fm.getDescent()) / 2);
        g.setComposite(old);
    }


    //  MOUSE HANDLING


    private void handleClick(Point p) {
        // Block menu clicks during zoom transitions to avoid mis-taps
        if (game.getLevelTransitionZoom() != null
                && game.getLevelTransitionZoom().isAnimating()) return;

        if (gearRect != null && gearRect.contains(p)) {
            game.togglePauseMenu();
            repaint();
            return;
        }

        if (game.isPaused()) {
            for (int i = 0; i < menuButtons.size(); i++) {
                if (menuButtons.get(i).rect.contains(p)) {
                    handleMenuAction(i);
                    repaint();
                    return;
                }
            }
        }
    }


    //Maps button index to game action.
    // 0 → mute toggle
    // 1 → volume up
    // 2 → volume down
    // 3 → resume
    // 4 → save
    // 5 → exit

    private void handleMenuAction(int index) {
        switch (index) {
            case 0 -> game.toggleMute();
            case 1 -> game.volumeUp();
            case 2 -> game.volumeDown();
            case 3 -> game.resumeGame();
            case 4 -> game.saveGame();
            case 5 -> game.exitGame();
        }
    }

    private void updateHover(Point p) {
        if (!game.isPaused()) { hoveredBtn = -1; return; }
        int prev = hoveredBtn;
        hoveredBtn = -1;
        for (int i = 0; i < menuButtons.size(); i++) {
            if (menuButtons.get(i).rect.contains(p)) { hoveredBtn = i; break; }
        }
        if ((gearRect != null && gearRect.contains(p)) || hoveredBtn >= 0)
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        else
            setCursor(Cursor.getDefaultCursor());
        if (hoveredBtn != prev) repaint();
    }


    //  LEVEL HUD


    private void drawLevel1HUD(Graphics2D g, Level1 level) {
        long secs = game.isPaused() && game.getFrozenTimerSeconds() >= 0
                ? game.getFrozenTimerSeconds()
                : level.getRemainingSeconds();
        drawTimer(g, secs);

        g.setFont(new Font("Calibre", Font.BOLD, 18));
        g.setColor(Color.BLACK);
        g.drawString("Food: " + game.getFoodCollected(), 11, 81);
        g.setColor(new Color(255, 220, 50));
        g.drawString("Food: " + game.getFoodCollected(), 10, 80);
    }

    private void drawLevel2HUD(Graphics2D g, Level2 level) {
        long secs = game.isPaused() && game.getFrozenTimerSeconds() >= 0
                ? game.getFrozenTimerSeconds()
                : level.getRemainingSeconds();
        drawTimer(g, secs);

        g.setFont(new Font("Calibre", Font.BOLD, 18));
        g.setColor(Color.BLACK);
        g.drawString("Food: " + game.getFoodCollected(), 11, 81);
        g.setColor(new Color(255, 220, 50));
        g.drawString("Food: " + game.getFoodCollected(), 10, 80);

        g.setFont(new Font("Calibre", Font.BOLD, 18));
        g.setColor(Color.BLACK);
        g.drawString("Rats caught: " + game.getCaughtRats(), 11, 106);
        g.setColor(new Color(255, 100, 100));
        g.drawString("Rats caught: " + game.getCaughtRats(), 10, 105);

        if (level.isPlayerFlashing()) {
            g.setColor(new Color(255, 0, 0, 80));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    private void drawLevel3HUD(Graphics2D g, Level3 level) {
        RatKing ratKing = level.getRatKing();
        if (ratKing == null) return;

        int barWidth = 300, barHeight = 30;
        int barX = (getWidth() - barWidth) / 2, barY = 15;

        g.setColor(Color.DARK_GRAY);
        g.fillRect(barX, barY, barWidth, barHeight);
        float xpPct = (float) ratKing.getCurrentXP() / ratKing.getMaxXP();
        g.setColor(new Color(180, 0, 200));
        g.fillRect(barX, barY, (int)(barWidth * xpPct), barHeight);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3));
        g.drawRect(barX, barY, barWidth, barHeight);

        g.setFont(new Font("Calibre", Font.BOLD, 14));
        String xpText = "Rat King HP: " + ratKing.getCurrentXP() + " / " + ratKing.getMaxXP();
        FontMetrics fm = g.getFontMetrics();
        int tx = barX + (barWidth - fm.stringWidth(xpText)) / 2;
        int ty = barY + ((barHeight - fm.getHeight()) / 2) + fm.getAscent();
        g.setColor(Color.BLACK); g.drawString(xpText, tx + 1, ty + 1);
        g.setColor(Color.WHITE); g.drawString(xpText, tx, ty);

        g.setFont(new Font("Calibre", Font.BOLD, 18));
        g.setColor(Color.BLACK);
        g.drawString("Rats to throw: " + game.getCaughtRats(), 11, 81);
        g.setColor(new Color(255, 150, 50));
        g.drawString("Rats to throw: " + game.getCaughtRats(), 10, 80);

        if (level.isPlayerFlashing()) {
            g.setColor(new Color(255, 0, 0, 80));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    private void drawTimer(Graphics2D g, long remainingSeconds) {
        long minutes = remainingSeconds / 60, seconds = remainingSeconds % 60;
        String timeText = String.format("%d:%02d", minutes, seconds);
        g.setFont(new Font("Calibre", Font.BOLD, 28));
        FontMetrics fm = g.getFontMetrics();
        int x = getWidth() - fm.stringWidth(timeText) - GEAR_SIZE - GEAR_MARGIN * 2 - 8;
        int y = 40;
        g.setColor(Color.BLACK);
        g.drawString(timeText, x + 1, y + 1);
        g.setColor(remainingSeconds <= 30 ? Color.RED : Color.WHITE);
        g.drawString(timeText, x, y);
    }

    private void drawLevelBadge(Graphics2D g, int levelNum) {
        String text = "Level " + levelNum;
        g.setFont(new Font("Calibre", Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        int x = getWidth() - fm.stringWidth(text) - GEAR_SIZE - GEAR_MARGIN * 2 - 8;
        int y = 65;
        g.setColor(Color.BLACK);
        g.drawString(text, x + 1, y + 1);
        g.setColor(new Color(200, 200, 200));
        g.drawString(text, x, y);
    }


    //  INNER CLASS — MenuButton


    private static class MenuButton {
        final Rectangle rect;
        final String    label;
        final Color     accent;
        MenuButton(Rectangle rect, String label, Color accent) {
            this.rect = rect; this.label = label; this.accent = accent;
        }
    }
}