package game;

import java.awt.*;

public class HealthBar {
    private int x, y;              // Position on screen
    private int width, height;      // Dimensions
    private int maxHealth;          // Maximum health
    private int currentHealth;      // Current health

    public HealthBar(int x, int y, int width, int height, int maxHealth) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.maxHealth = maxHealth;
        this.currentHealth = maxHealth;
    }

    public void setCurrentHealth(int health) {
        this.currentHealth = Math.max(0, Math.min(health, maxHealth));
    }



    public void draw(Graphics2D g) {
        // Draw background (empty health bar)
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x, y, width, height);

        //Calculate health bar fill width
        float healthPercentage = (float) currentHealth / maxHealth;
        int fillWidth = (int) (width * healthPercentage);

        //Determine color based on health level
        Color healthColor;
        if (healthPercentage > 0.6f) {
            healthColor = new Color(0, 200, 0); // Green
        } else if (healthPercentage > 0.3f) {
            healthColor = new Color(255, 165, 0); // Orange
        } else {
            healthColor = new Color(200, 0, 0); // Red
        }

        //Draw filled portion
        g.setColor(healthColor);
        g.fillRect(x, y, fillWidth, height);

        //Draw border
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(3));
        g.drawRect(x, y, width, height);

        //Draw health text
        g.setColor(Color.WHITE);
        g.setFont(new Font("Calibre", Font.BOLD, 16));
        String healthText = currentHealth + " / " + maxHealth;
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (width - fm.stringWidth(healthText)) / 2;
        int textY = y + ((height - fm.getHeight()) / 2) + fm.getAscent();

        //Draw text shadow for better visibility
        g.setColor(Color.BLACK);
        g.drawString(healthText, textX + 1, textY + 1);
        g.setColor(Color.WHITE);
        g.drawString(healthText, textX, textY);
    }
}