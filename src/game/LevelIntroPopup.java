package game;

import city.cs.engine.World;
import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;

//
// LevelIntroPopup:

// A reusable modal popup shown at the start of each level.
//
// Displays a title and level-specific instructions
// Shows a glowing “Click here to begin” button
// Pauses the physics world while visible so the player cannot fall through the floor during transitions
// Resumes the world when dismissed
//
// Used by Level1, Level2, and Level3 to create a consistent,
// polished introduction screen for each level.

// Usage:
//   LevelIntroPopup.show(parentFrame, world, "Level 2", "Your instructions...");
//

public class LevelIntroPopup {

    // Shows the popup and blocks until the player clicks "begin"
    public static void show(JFrame parentFrame, World world, String title, String instructions) {

        // Pause physics while the popup is open
        if (world != null) world.stop();

        // Create the modal dialog
        JDialog dialog = new JDialog(parentFrame, title, true);
        dialog.setSize(900, 800);
        dialog.setLocationRelativeTo(parentFrame);
        dialog.setResizable(false);
        dialog.setLayout(new BorderLayout(20, 20));


        // BACKGROUND PANEL — soft lilac gradient for atmosphere

        JPanel background = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g;

                // Vertical gradient from light lilac → deep purple
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(180, 160, 220),
                        0, getHeight(), new Color(120, 90, 160)
                );

                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        background.setLayout(new BorderLayout(20, 20));
        dialog.setContentPane(background);


        // TITLE — large serif heading with accent underline

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Serif", Font.BOLD, 36));
        titleLabel.setForeground(new Color(255, 240, 255));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setBorder(BorderFactory.createEmptyBorder(40, 20, 10, 20));
        titlePanel.add(titleLabel);

        // Underline bar for visual polish
        JPanel underline = new JPanel();
        underline.setMaximumSize(new Dimension(250, 4));
        underline.setBackground(new Color(200, 120, 255));
        underline.setAlignmentX(Component.CENTER_ALIGNMENT);

        titlePanel.add(Box.createVerticalStrut(8));
        titlePanel.add(underline);


        // INSTRUCTIONS CARD — semi-transparent purple panel

        JTextArea text = new JTextArea(instructions);
        text.setFont(new Font("Calibri", Font.PLAIN, 20));
        text.setForeground(new Color(250, 240, 255));
        text.setOpaque(false);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(new Color(70, 50, 110, 180)); // translucent purple
        card.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));
        card.add(text, BorderLayout.CENTER);

        // Scroll pane ensures long instructions never overflow
        JScrollPane scrollPane = new JScrollPane(card);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);


        // BEGIN BUTTON — glowing purple pulse animation

        final Color NORMAL = new Color(140, 80, 200);
        final Color ALT    = new Color(100, 40, 160);

        JButton beginBtn = new JButton("Click here to begin");
        beginBtn.setFont(new Font("Calibri", Font.BOLD, 20));
        beginBtn.setForeground(Color.WHITE);
        beginBtn.setBackground(NORMAL);
        beginBtn.setFocusPainted(false);
        beginBtn.setBorder(BorderFactory.createEmptyBorder(14, 32, 14, 32));
        beginBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Flash animation toggles between two purple shades
        Timer flash = new Timer(500, e -> {
            Color c = beginBtn.getBackground();
            beginBtn.setBackground(c.equals(NORMAL) ? ALT : NORMAL);
        });
        flash.start();

        JPanel buttonPanel = new JPanel();
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 40, 20));
        buttonPanel.add(beginBtn);


        // ADD COMPONENTS TO DIALOG

        background.add(titlePanel, BorderLayout.NORTH);
        background.add(scrollPane, BorderLayout.CENTER);
        background.add(buttonPanel, BorderLayout.SOUTH);

        // Clicking the button closes the popup and resumes physics
        beginBtn.addActionListener(e -> {
            flash.stop();
            dialog.dispose();
            if (world != null) world.start();
        });

        // Show the popup (blocks until dismissed)
        dialog.setVisible(true);
    }
}
