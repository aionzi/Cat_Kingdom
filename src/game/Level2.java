package game;

import city.cs.engine.*;
import city.cs.engine.Shape;
import org.jbox2d.common.Vec2;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;

//
// Level 2 – Rat Hunt
// The player must collect food to survive AND catch rats running
// along the bottom of the screen.

// Touching a rat damages the player (-5 health)
// Attacking near a rat (Down arrow) catches it
// Caught rats are stored for Level 3’s boss fight
// Level ends after LEVEL_DURATION ms

// This level introduces pressure, hazards, and resource gathering.

public class Level2 implements Level {

    // Total time allowed for the level (60 seconds)
    private static final long LEVEL_DURATION  = 60 * 1000;

    // Maximum number of rats that can be active at once
    private static final int MAX_ACTIVE_RATS = 3;

    // Distance within which the player's attack can catch a rat
    private static final float ATTACK_RANGE = 3f;

    // Duration of the red flash effect after taking damage
    private static final long FLASH_DURATION = 1000;

    // Damage dealt when a rat touches the player
    private static final int RAT_DAMAGE = 5;

    // Cooldown between rat damage hits so the player isn’t drained instantly
    private static final long DAMAGE_COOLDOWN = 1500;

    private World world;   // Physics world for this level
    private Game  game;    // Reference to the main Game controller

    private BackgroundMusic music;  // Level 2 soundtrack

    private GroundBuilder   groundBuilder;    // Builds sand ground
    private PlatformBuilder platformBuilder;  // Builds icy platforms
    private FoodCollectible foodCollectible;  // Fish collectible

    // Decorative scenery objects
    private StaticBody palmDecoration;
    private StaticBody beachballDecoration;

    // Active rats in the level
    private ArrayList<Rat> rats = new ArrayList<>();

    private long    startTime;      // When the level began
    private boolean complete = false;

    // Flashing effect when the player takes damage
    private boolean isFlashing     = false;
    private long    flashStartTime = 0;

    // Tracks last time the player took damage from a rat
    private long lastDamageTime = 0;

    public Level2(World world, Game game) {
        this.world = world;
        this.game  = game;
    }

    @Override
    public void start() {

        // Show the level intro popup (pauses physics until dismissed)
        LevelIntroPopup.show(
                game.getMainFrame(),
                world,
                "Level 2 – Rat Hunt!",
                "Objective:\n" +
                        "  Collect as much food as you can to keep your health up.\n" +
                        "  Catch rats using the Down arrow key — you'll need them in Level 3!\n\n" +
                        "Watch out:\n" +
                        "  Touching a rat will flash the screen red and cost you 5 health.\n" +
                        "  You have a time limit — collect as many rats as possible!\n\n" +
                        "Controls:\n" +
                        "  ← →   Move\n" +
                        "  ↑     Jump\n" +
                        "  ↓     Attack / Catch rat\n" +
                        "  Esc   Pause menu"
        );

        // Build the sandy ground
        groundBuilder = new GroundBuilder(world, "data/sand.png");
        groundBuilder.createGround();

        // Build icy platforms for vertical movement
        platformBuilder = new PlatformBuilder(
                world,
                "data/platforms/ice.png",
                "data/platforms/ice2.png"
        );
        platformBuilder.createPlatforms();

        // Spawn the fish collectible
        foodCollectible = new FoodCollectible(world, game);

        // Add palm trees and beach decorations
        createDecoration();

        // Spawn the initial wave of rats
        spawnRats();

        // Record the start time AFTER the popup closes
        startTime = System.currentTimeMillis();

        // Register and play Level 2 music
        music = new BackgroundMusic("data/LEVEL2OST.wav");
        game.setActiveMusic(music);
        music.play();

        System.out.println("Level 2 started!");
    }

    // Creates decorative palm trees and a moving beach ball
    private void createDecoration() {
        Shape palmShape = new BoxShape(1f, 2f);

        palmDecoration = new StaticBody(world);
        new GhostlyFixture(palmDecoration, palmShape);
        palmDecoration.setPosition(new Vec2(1f, -8.5f));
        palmDecoration.addImage(new BodyImage("data/GIFS AND SPRITES/palm.gif", 6f));

        beachballDecoration = new StaticBody(world);
        new GhostlyFixture(beachballDecoration, palmShape);
        beachballDecoration.setPosition(new Vec2(5f, -10f));
        beachballDecoration.addImage(new BodyImage("data/movingbeachball.gif", 3f));
    }

    // Spawns the initial set of rats
    private void spawnRats() {
        for (int i = 0; i < MAX_ACTIVE_RATS; i++) spawnRat();
    }

    // Spawns a single rat at a random X position along the bottom
    private void spawnRat() {
        float x = -18f + (float)(Math.random() * 36f);
        Rat rat = new Rat(world, new Vec2(x, -10f));
        rats.add(rat);
        attachRatCollisionListener(rat);
    }

    // Adds collision logic for when a rat touches the player
    private void attachRatCollisionListener(Rat rat) {
        rat.addCollisionListener(new CollisionListener() {
            @Override
            public void collide(CollisionEvent e) {

                // Only damage if the rat is not already caught
                if (!rat.isCaught() && e.getOtherBody() == game.getPlayerSprite()) {

                    long now = System.currentTimeMillis();

                    // Enforce damage cooldown
                    if (now - lastDamageTime >= DAMAGE_COOLDOWN) {
                        lastDamageTime = now;
                        game.damagePlayer(RAT_DAMAGE);
                        startFlash();
                        System.out.println("Rat hit the cat! -5 health");
                    }
                }
            }
        });
    }

    // Starts the red flash effect on the screen
    public void startFlash() {
        isFlashing     = true;
        flashStartTime = System.currentTimeMillis();
    }

    // Called when the player presses Down to attack/catch rats
    public void performAttack() {

        Vec2 playerPos = game.getPlayer().getPosition();

        for (Rat rat : rats) {

            // Skip rats already caught
            if (rat.isCaught()) continue;

            Vec2 ratPos = rat.getPosition();

            // Calculate distance between player and rat
            float distance = (float) Math.sqrt(
                    Math.pow(playerPos.x - ratPos.x, 2) +
                            Math.pow(playerPos.y - ratPos.y, 2)
            );

            // If within attack range, catch the rat
            if (distance <= ATTACK_RANGE) {
                rat.catchRat();
                game.addCaughtRat();
                System.out.println("Rat caught! Total: " + game.getCaughtRats());
                break;
            }
        }
    }

    @Override
    public void update() {

        // If the level is already complete, skip updates
        if (complete) return;

        // Update all rats (movement, animations, etc.)
        for (Rat rat : rats) rat.update();

        // Remove rats that have finished their despawn animation
        Iterator<Rat> it = rats.iterator();
        while (it.hasNext()) {
            Rat rat = it.next();
            if (rat.isReadyToRemove()) {
                rat.destroy();
                it.remove();
            }
        }

        // Ensure the number of active rats stays at MAX_ACTIVE_RATS
        long activeRats = rats.stream().filter(r -> !r.isCaught()).count();
        while (activeRats < MAX_ACTIVE_RATS) {
            spawnRat();
            activeRats++;
        }

        // End the flash effect after FLASH_DURATION ms
        if (isFlashing &&
                System.currentTimeMillis() - flashStartTime >= FLASH_DURATION) {
            isFlashing = false;
        }

        // Check if the level timer has expired
        long elapsed = System.currentTimeMillis() - startTime - game.getTotalPausedMillis();
        if (elapsed >= LEVEL_DURATION) complete = true;
    }

    @Override
    public void cleanup() {

        // Destroy all rats
        for (Rat rat : rats) rat.destroy();
        rats.clear();

        // Stop and unload music
        if (music != null) {
            music.stop();
            music = null;
        }

        // Destroy collectibles and decorations
        if (foodCollectible     != null) foodCollectible.destroy();
        if (palmDecoration      != null) palmDecoration.destroy();
        if (beachballDecoration != null) beachballDecoration.destroy();

        // Destroy platforms
        if (platformBuilder != null)
            for (StaticBody p : platformBuilder.getPlatforms()) p.destroy();

        // Destroy ground tiles
        if (groundBuilder != null) groundBuilder.destroyGround();

        System.out.println("Level 2 cleaned up.");
    }

    @Override
    public boolean isComplete() { return complete; }

    // Returns how many seconds remain before the level ends
    public long getRemainingSeconds() {
        long elapsed = System.currentTimeMillis() - startTime - game.getTotalPausedMillis();
        return Math.max(0, (LEVEL_DURATION - elapsed) / 1000);
    }

    // Used by GameView to draw the red flash overlay
    public boolean isPlayerFlashing() { return isFlashing; }
}
