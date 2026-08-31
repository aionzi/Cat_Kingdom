package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;


// Level 1:
// The player collects as much food as possible within the time limit.
// When the timer expires, the level is marked complete and the Game
// transitions to Level 2.
// This level is intentionally simple: no enemies, no hazards,
// just movement, exploration, and learning the core mechanics.
//

public class Level1 implements Level {

    // Total duration of the level (60 seconds)
    private static final long LEVEL_DURATION = 60 * 1000;

    private World world;   // Physics world for this level
    private Game  game;    // Reference to the main Game controller

    private GroundBuilder   groundBuilder;    // Builds the ground tiles
    private PlatformBuilder platformBuilder;  // Builds the floating platforms
    private FoodCollectible foodCollectible;  // The fish collectible
    private BackgroundMusic music;            // Level 1 soundtrack

    // Decorative scenery objects (purely visual, no collisions)
    private StaticBody treeDecoration;
    private StaticBody tree2Decoration;
    private StaticBody birchtreeDecoration;
    private StaticBody birchtree2Decoration;
    private StaticBody rosebushDecoration;
    private StaticBody rosebush2Decoration;
    private StaticBody elderberryDecoration;
    private StaticBody elderberry2Decoration;
    private StaticBody oakDecoration;
    private StaticBody oak2Decoration;

    private long    startTime;        // When the level began
    private boolean complete = false; // Whether the level is finished
    private int     foodCollected = 0; // Tracks food collected in this level

    public Level1(World world, Game game) {
        this.world = world;
        this.game  = game;
    }

    @Override
    public void start() {

        // Build the ground using the Level 1 tileset
        groundBuilder = new GroundBuilder(world, "data/Singular.png");
        groundBuilder.createGround();

        // Build the platforms the player can jump on
        platformBuilder = new PlatformBuilder(
                world,
                "data/platforms/Green.png",
                "data/platforms/Green2.png"
        );
        platformBuilder.createPlatforms();

        // Spawn the first fish collectible
        foodCollectible = new FoodCollectible(world, game);

        // Record the moment the level begins (used for the timer)
        startTime = System.currentTimeMillis();

        // Create all decorative trees, bushes, and plants
        createDecoration();

        // Register the music with Game so volume/mute settings apply correctly
        music = new BackgroundMusic("data/LEVEL1OST.wav");
        game.setActiveMusic(music);
        music.play();

        System.out.println("Level 1 started!");
    }

    // Creates all decorative scenery objects for Level 1
    // These use GhostlyFixture so they do not block the player
    private void createDecoration() {

        // Tree decorations
        Shape treeShape = new BoxShape(1f, 2f);

        treeDecoration = new StaticBody(world);
        new GhostlyFixture(treeDecoration, treeShape);
        treeDecoration.setPosition(new Vec2(-15f, -8.5f));
        treeDecoration.addImage(new BodyImage("data/ash-ezgif.com-gif-maker.gif", 6f));

        tree2Decoration = new StaticBody(world);
        new GhostlyFixture(tree2Decoration, treeShape);
        tree2Decoration.setPosition(new Vec2(15f, -8.5f));
        tree2Decoration.addImage(new BodyImage("data/ash-ezgif.com-gif-maker.gif", 6f));

        // Birch trees
        Shape birchtreeShape = new BoxShape(1f, 2f);

        birchtree2Decoration = new StaticBody(world);
        new GhostlyFixture(birchtree2Decoration, birchtreeShape);
        birchtree2Decoration.setPosition(new Vec2(-18f, -8.5f));
        birchtree2Decoration.addImage(new BodyImage("data/birch-ezgif.com-effects.gif", 6f));

        birchtreeDecoration = new StaticBody(world);
        new GhostlyFixture(birchtreeDecoration, birchtreeShape);
        birchtreeDecoration.setPosition(new Vec2(18f, -8.5f));
        birchtreeDecoration.addImage(new BodyImage("data/birch-ezgif.com-effects.gif", 6f));

        // Rose bushes
        Shape rosebushShape = new BoxShape(1f, 1f);

        rosebush2Decoration = new StaticBody(world);
        new GhostlyFixture(rosebush2Decoration, rosebushShape);
        rosebush2Decoration.setPosition(new Vec2(8f, -10.5f));
        rosebush2Decoration.addImage(new BodyImage("data/rose2-ezgif.com-gif-maker.gif", 3f));

        rosebushDecoration = new StaticBody(world);
        new GhostlyFixture(rosebushDecoration, rosebushShape);
        rosebushDecoration.setPosition(new Vec2(-8f, -10.5f));
        rosebushDecoration.addImage(new BodyImage("data/rose2-ezgif.com-gif-maker.gif", 3f));

        // Elderberry bushes
        elderberry2Decoration = new StaticBody(world);
        new GhostlyFixture(elderberry2Decoration, rosebushShape);
        elderberry2Decoration.setPosition(new Vec2(4f, -10.5f));
        elderberry2Decoration.addImage(new BodyImage("data/elberberry-ezgif.com-gif-maker.gif", 2f));

        elderberryDecoration = new StaticBody(world);
        new GhostlyFixture(elderberryDecoration, rosebushShape);
        elderberryDecoration.setPosition(new Vec2(-4f, -10.5f));
        elderberryDecoration.addImage(new BodyImage("data/elberberry-ezgif.com-gif-maker.gif", 2f));

        // Oak trees
        oak2Decoration = new StaticBody(world);
        new GhostlyFixture(oak2Decoration, rosebushShape);
        oak2Decoration.setPosition(new Vec2(-16f, -8.5f));
        oak2Decoration.addImage(new BodyImage("data/oak1-ezgif.com-effects.gif", 7f));

        oakDecoration = new StaticBody(world);
        new GhostlyFixture(oakDecoration, rosebushShape);
        oakDecoration.setPosition(new Vec2(16f, -8.5f));
        oakDecoration.addImage(new BodyImage("data/oak1-ezgif.com-effects.gif", 7f));
    }

    @Override
    public void update() {

        // If the level is already complete, no need to update anything
        if (complete) return;

        // Calculate how long the player has been in the level,
        // subtracting any time spent paused
        long elapsed = System.currentTimeMillis() - startTime - game.getTotalPausedMillis();

        // When the timer runs out, the level ends
        if (elapsed >= LEVEL_DURATION) complete = true;
    }

    @Override
    public void cleanup() {

        // Stop and unload the music
        if (music != null) {
            music.stop();
            music = null;
        }

        // Destroy the fish collectible
        if (foodCollectible != null) foodCollectible.destroy();

        // Destroy all platforms
        if (platformBuilder != null)
            for (StaticBody p : platformBuilder.getPlatforms()) p.destroy();

        // Destroy all decorative objects
        if (tree2Decoration        != null) tree2Decoration.destroy();
        if (birchtree2Decoration   != null) birchtree2Decoration.destroy();
        if (rosebush2Decoration    != null) rosebush2Decoration.destroy();
        if (elderberry2Decoration  != null) elderberry2Decoration.destroy();
        if (oak2Decoration         != null) oak2Decoration.destroy();
        if (treeDecoration         != null) treeDecoration.destroy();
        if (birchtreeDecoration    != null) birchtreeDecoration.destroy();
        if (rosebushDecoration     != null) rosebushDecoration.destroy();
        if (elderberryDecoration   != null) elderberryDecoration.destroy();
        if (oakDecoration          != null) oakDecoration.destroy();

        // Destroy the ground tiles
        if (groundBuilder != null) groundBuilder.destroyGround();

        System.out.println("Level 1 cleaned up.");
    }

    @Override
    public boolean isComplete() {
        return complete;
    }

    // Returns how many seconds remain before the level ends
    public long getRemainingSeconds() {
        long elapsed = System.currentTimeMillis() - startTime - game.getTotalPausedMillis();
        return Math.max(0, (LEVEL_DURATION - elapsed) / 1000);
    }
}
