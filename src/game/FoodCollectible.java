package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import java.util.Random;

public class FoodCollectible extends StaticBody {

    // Amount of health restored when the player collects a fish
    private static final int HEALTH_BOOST = 5;

    // References to the world and game so we can heal the player and respawn the fish
    private World world;
    private Game game;

    // Random generator for spawning the fish in different locations
    private Random random;

    // Tracks whether the fish is currently active and collectible
    private boolean isActive;

    // The fish sprite image
    private BodyImage foodImage;

    // Spawn boundaries for random placement inside the level
    // These define the rectangular region where the fish is allowed to appear
    private static final float MIN_X = -15f;
    private static final float MAX_X = 15f;
    private static final float MIN_Y = -8f;
    private static final float MAX_Y = 8f;

    public FoodCollectible(World world, Game game) {
        // Create a small static body (fish does not move)
        super(world, new BoxShape(0.5f, 0.5f));

        this.world = world;
        this.game = game;
        this.random = new Random();
        this.isActive = true;

        // Add the fish sprite
        foodImage = new BodyImage("data/fishnewplsworl.png", 1.5f);
        addImage(foodImage);

        // Spawn the fish at a random location inside the allowed boundaries
        spawnAtRandomPosition();

        // Collision listener to detect when the player touches the fish
        addCollisionListener(new CollisionListener() {
            @Override
            public void collide(CollisionEvent e) {

                // Only trigger if the fish is active AND the player touched it
                if (isActive && e.getOtherBody() == game.getPlayerSprite()) {
                    collectFood();
                }
            }
        });

        // Optional: timed despawn system (disabled for now)
        // startDespawnTimer();
    }

    // Spawns the fish at a random position inside the defined boundaries
    private void spawnAtRandomPosition() {

        // Generate random X and Y inside the allowed rectangle
        float x = MIN_X + random.nextFloat() * (MAX_X - MIN_X);
        float y = MIN_Y + random.nextFloat() * (MAX_Y - MIN_Y);

        // Move the fish to the new location
        setPosition(new Vec2(x, y));

        // Ensure the image is visible (in case it was removed earlier)
        removeAllImages();
        addImage(foodImage);

        // Mark the fish as active again
        isActive = true;

        System.out.println("Food spawned at: (" + x + ", " + y + ")");
    }

    // Handles what happens when the player collects the fish
    private void collectFood() {

        // Prevent double-collecting if something weird happens
        if (!isActive) return;

        System.out.println("Food collected! +5 health");

        // Heal the player by the defined amount
        game.healPlayer(HEALTH_BOOST);

        // Track total food collected across all levels (for stats or achievements)
        game.incrementFoodCollected();

        // Immediately respawn the fish somewhere else
        spawnAtRandomPosition();
    }
}
