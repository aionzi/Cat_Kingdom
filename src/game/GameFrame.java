package game;

import city.cs.engine.*;
import java.awt.*;
import javax.swing.*;

//GameFrame. This class handles the visual rendering of the game world
public class GameFrame extends UserView {


    // Background image to be displayed behind the game world
    private Image background;


    public GameFrame(World world, int width, int height, String backgroundPath) {
        super(world, width, height);
        background = new ImageIcon(backgroundPath).getImage();
    }

    public void setBackground(String backgroundPath) {
        background = new ImageIcon(backgroundPath).getImage();
        repaint();
    }

    //Paints the background behind all game objects.
    @Override
    protected void paintBackground(Graphics2D g) {

        // Draw the background image to fill the entire panel
        // Parameters:
        // 0,0 = top-left corner of the panel
        // getWidth(), getHeight() = scale image to fill the entire view
        // 'this' = image observer (required by drawImage)
        g.drawImage(background, 0, 0, getWidth(), getHeight(), this);

        // This draws behind all physics bodies rendered by UserView
        // To draw on top of bodies, override paintForeground(Graphics2D g)
    }

    public void showSaveConfirmation() {
        
    }
}