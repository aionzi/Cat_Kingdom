package game;


//Level interface.
//All game levels implement this to provide a consistent lifecycle.
//Game.java calls these methods to manage level transitions.

public interface Level {

    //Called once when the level starts. Sets up bodies, timers, enemies etc.
    void start();

    // Called every game loop tick (~60fps). Handles logic updates.
    void update();

    // Called when the level ends. Cleans up bodies and timers.
    void cleanup();

    // Returns true when this level's win/end condition has been met.
    boolean isComplete();
}