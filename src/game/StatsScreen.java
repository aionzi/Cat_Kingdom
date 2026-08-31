package game;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;


// StatsScreen:

// A full-screen dialog shown at the end of every game session,
// whether the player wins or loses.
//
// Displays two stat cards side-by-side:
//
//   LEFT  — Stats from THIS RUN (food, rats, health, level, outcome)
//   RIGHT — ALL-TIME BESTS (highest values ever recorded)
//
// Includes a “Return to Main Menu” button that closes this dialog
// and triggers a callback supplied by Game, which reopens the menu.
//
// The screen uses a dark vignette background, neon accents,
// and rounded stat cards to match the game’s aesthetic.


public class StatsScreen extends JDialog {

    //  Colour palette for the UI
    private static final Color BG_DEEP      = new Color(10,   6,  26);
    private static final Color BG_CARD      = new Color(22,  14,  52, 240);
    private static final Color BORDER_COL   = new Color(160,   0, 190);
    private static final Color ACCENT_GOLD  = new Color(255, 210,  55);
    private static final Color ACCENT_CYAN  = new Color( 70, 210, 255);
    private static final Color ACCENT_GREEN = new Color( 60, 225, 120);
    private static final Color ACCENT_RED   = new Color(255,  70,  70);
    private static final Color TEXT_DIM     = new Color(180, 165, 220);
    private static final Color TEXT_BRIGHT  = new Color(235, 225, 255);

    // Callback fired when the player clicks “Return to Main Menu”
    private final Runnable onReturnToMenu;


    //  CONSTRUCTORS


    // Main constructor used by Game
    public StatsScreen(JFrame parent, boolean won, Runnable onReturnToMenu) {
        super(parent, won ? "Victory!" : "Game Over", true);
        this.onReturnToMenu = onReturnToMenu;
        init(parent, won);
    }

    // Legacy constructor (no callback)
    public StatsScreen(JFrame parent, boolean won) {
        this(parent, won, null);
    }

    // Builds and displays the dialog
    private void init(JFrame parent, boolean won) {
        setUndecorated(true);
        setSize(820, 600);
        setLocationRelativeTo(parent);

        // Load all stats from disk
        StatsTracker.AllStats s = StatsTracker.load();

        // Build the UI root panel
        JPanel root = buildRoot(s, won);
        add(root);

        setVisible(true);
    }


    //  ROOT PANEL — background + header + body + footer


    private JPanel buildRoot(StatsTracker.AllStats s, boolean won) {

        JPanel root = new JPanel(new BorderLayout()) {

            // Paints the dark background + vignette glow
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g;

                // Base deep purple background
                g2.setColor(BG_DEEP);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Radial vignette for atmosphere
                RadialGradientPaint vignette = new RadialGradientPaint(
                        getWidth() / 2f, getHeight() / 2f,
                        getWidth() * 0.75f,
                        new float[]{0f, 1f},
                        new Color[]{
                                new Color(60, 0, 90, 0),
                                new Color(30, 0, 60, 180)
                        }
                );

                g2.setPaint(vignette);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };

        root.setOpaque(false);
        root.setBorder(BorderFactory.createLineBorder(BORDER_COL, 2));

        root.add(buildHeader(won), BorderLayout.NORTH);
        root.add(buildBody(s),     BorderLayout.CENTER);
        root.add(buildFooter(),    BorderLayout.SOUTH);

        return root;
    }


    //  HEADER — outcome banner + subtitle


    private JPanel buildHeader(boolean won) {

        JPanel hdr = new JPanel(new BorderLayout()) {

            // Gradient banner background
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;

                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(40, 10, 80),
                        getWidth(), 0, new Color(80, 0, 120)
                );

                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };

        hdr.setPreferredSize(new Dimension(0, 80));
        hdr.setOpaque(false);

        // Outcome text + emoji
        String emoji   = won ? "🏆" : "💀";
        String outcome = won
                ? "VICTORY — THE RAT KING FALLS!"
                : "GAME OVER — YOU HAVE FALLEN";

        JLabel titleLbl = new JLabel(
                emoji + "  " + outcome + "  " + emoji,
                SwingConstants.CENTER
        );
        titleLbl.setFont(new Font("Serif", Font.BOLD | Font.ITALIC, 22));
        titleLbl.setForeground(won ? ACCENT_GOLD : ACCENT_RED);
        titleLbl.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));

        JLabel subLbl = new JLabel("GAME STATISTICS", SwingConstants.CENTER);
        subLbl.setFont(new Font("Calibri", Font.PLAIN, 13));
        subLbl.setForeground(TEXT_DIM);
        subLbl.setBorder(BorderFactory.createEmptyBorder(0, 20, 8, 20));

        JPanel inner = new JPanel(new BorderLayout());
        inner.setOpaque(false);
        inner.add(titleLbl, BorderLayout.CENTER);
        inner.add(subLbl,   BorderLayout.SOUTH);

        hdr.add(inner, BorderLayout.CENTER);

        // Thin divider line
        JPanel line = new JPanel();
        line.setBackground(BORDER_COL);
        line.setPreferredSize(new Dimension(0, 2));
        hdr.add(line, BorderLayout.SOUTH);

        return hdr;
    }


    //  BODY — two stat cards side-by-side


    private JPanel buildBody(StatsTracker.AllStats s) {

        JPanel body = new JPanel(new GridLayout(1, 2, 16, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 12, 24));

        body.add(buildRunCard(s));      // Left card — this run
        body.add(buildAllTimeCard(s));  // Right card — all-time bests

        return body;
    }

    // Builds the left card: stats from the most recent run
    private JPanel buildRunCard(StatsTracker.AllStats s) {

        JPanel card = makeCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        addCardTitle(card, "🐱  THIS RUN", ACCENT_CYAN);
        addDivider(card);

        String outcome = s.lastWon() ? "Victory 🏆" : "Defeated 💀";
        Color  ocCol   = s.lastWon() ? ACCENT_GREEN : ACCENT_RED;

        addStatRow(card, "Outcome",        outcome,                      ocCol);
        addStatRow(card, "Level Reached",  "Level " + s.lastLevel(),    ACCENT_CYAN);
        addStatRow(card, "Food Collected", String.valueOf(s.lastFood()), ACCENT_GOLD);
        addStatRow(card, "Rats Thrown",    String.valueOf(s.lastRats()), new Color(255, 130, 50));
        addStatRow(card, "Final Health",   s.lastHealth() + " HP",       ACCENT_GREEN);

        addDivider(card);
        addSmallNote(card, "Played: " + s.lastDate());

        return card;
    }

    // Builds the right card: all-time best stats
    private JPanel buildAllTimeCard(StatsTracker.AllStats s) {

        JPanel card = makeCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        addCardTitle(card, "🌟  ALL-TIME BESTS", ACCENT_GOLD);
        addDivider(card);

        addStatRow(card, "Highest Level",    "Level " + s.atLevel(),    ACCENT_CYAN);
        addStatRow(card, "Most Food",        String.valueOf(s.atFood()), ACCENT_GOLD);
        addStatRow(card, "Most Rats Thrown", String.valueOf(s.atRats()), new Color(255, 130, 50));
        addStatRow(card, "Best Health",      s.atHealth() + " HP",       ACCENT_GREEN);
        addStatRow(card, "Total Wins",       String.valueOf(s.atWins()), ACCENT_GOLD);
        addStatRow(card, "Total Games",      String.valueOf(s.atGames()), TEXT_DIM);

        addDivider(card);
        addSmallNote(card, "Best set: " + s.atBestDate());

        return card;
    }


    //  FOOTER — Return to Main Menu button


    private JPanel buildFooter() {

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 12));
        footer.setOpaque(false);

        footer.setBorder(BorderFactory.createMatteBorder(
                1, 0, 0, 0,
                new Color(60, 40, 100)
        ));

        JButton menuBtn = styledButton(
                "⬅ Main Menu",
                new Color(160, 0, 190),
                Color.WHITE,
                210
        );

        menuBtn.addActionListener(e -> {
            dispose();
            if (onReturnToMenu != null) onReturnToMenu.run();
        });

        footer.add(menuBtn);
        return footer;
    }


    //  COMPONENT FACTORIES — reusable UI builders


    // Creates a rounded stat card with border + background
    private JPanel makeCard() {

        JPanel card = new JPanel() {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                // Card background
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

                // Card border
                g2.setColor(BORDER_COL);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        18, 18
                );
            }
        };

        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        return card;
    }

    // Adds a title label to a stat card
    private void addCardTitle(JPanel card, String text, Color col) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Serif", Font.BOLD, 17));
        lbl.setForeground(col);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(lbl);
        card.add(Box.createVerticalStrut(6));
    }

    // Adds a thin divider line between stat sections
    private void addDivider(JPanel card) {
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(80, 50, 120));
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(sep);
        card.add(Box.createVerticalStrut(8));
    }

    // Adds a single stat row (label on left, value on right)
    private void addStatRow(JPanel card, String label, String value, Color valueColor) {

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel keyLbl = new JLabel(label);
        keyLbl.setFont(new Font("Calibri", Font.PLAIN, 14));
        keyLbl.setForeground(TEXT_DIM);

        JLabel valLbl = new JLabel(value);
        valLbl.setFont(new Font("Calibri", Font.BOLD, 15));
        valLbl.setForeground(valueColor);

        row.add(keyLbl, BorderLayout.WEST);
        row.add(valLbl, BorderLayout.EAST);

        card.add(row);
        card.add(Box.createVerticalStrut(4));
    }

    // Adds a small italic note at the bottom of a card
    private void addSmallNote(JPanel card, String text) {
        card.add(Box.createVerticalStrut(4));

        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Calibri", Font.ITALIC, 11));
        lbl.setForeground(new Color(120, 110, 160));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(lbl);
    }

    // Creates a stylized rounded button with hover glow
    private JButton styledButton(String label, Color bg, Color fg, int width) {

        JButton btn = new JButton(label) {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                // Hover effect: brighten background
                g2.setColor(getModel().isRollover() ? bg.brighter() : bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

                super.paintComponent(g);
            }
        };

        btn.setFont(new Font("Calibri", Font.BOLD, 14));
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(width, 38));

        return btn;
    }
}
