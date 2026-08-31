package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import java.util.Random;


//Rat:
//An enemy that patrols the bottom of the screen in Level 2.
//Moves left and right randomly.
//If it touches the player (cat), the cat flashes red and loses 5 health.
//Can be attacked (caught) by the player via the down arrow key.

public class Rat extends Walker {

    // Shape and image
    private static final Shape RAT_SHAPE = new BoxShape(0.6f, 0.5f);
    private static final String RAT_IMAGE_RIGHT = "data/GIFS AND SPRITES/ratsmall.gif"; // placeholder - replace with actual rat sprite
    private static final String RAT_IMAGE_LEFT  = "data/flippedrat.gif";
    private static final float IMAGE_SCALE = 2f;


    private boolean facingRight;


    // Movement
    private static final float MOVE_SPEED = 3f;
    private float direction = 1f; // 1 = right, -1 = left

    // Boundary patrol limits
    private static final float LEFT_LIMIT = -18f;
    private static final float RIGHT_LIMIT = 18f;

    // Random direction change interval (ms)
    private static final long DIRECTION_CHANGE_INTERVAL = 2000;
    private long lastDirectionChange = 0;

    private Random random;

    // Dead rat gif shown briefly before the rat is removed from the world
    private static final String DEAD_RAT_IMAGE = "data/GIFS AND SPRITES/deadrat.gif";

    // How long the dead gif shows before the rat is fully removed (ms)
    private static final long DEATH_DISPLAY_DURATION = 500;

    // Whether this rat has been caught by the player
    private boolean caught = false;

    // Whether this rat is in its dying animation state
    private boolean dying = false;

    // Timestamp when dying animation started
    private long dyingStartTime = 0;

    // Whether this rat is fully done and ready to be destroyed by Level2
    private boolean readyToRemove = false;

    public Rat(World world, Vec2 startPosition) {
        super(world, RAT_SHAPE);
        setPosition(startPosition);
        facingRight = direction > 0;
        updateSpriteDirection();
        this.random = new Random();

        // Start moving in a random direction
        direction = random.nextBoolean() ? 1f : -1f;
        lastDirectionChange = System.currentTimeMillis();
    }

    private void updateSpriteDirection() {
        removeAllImages();

        if (facingRight) {
            addImage(new BodyImage(RAT_IMAGE_RIGHT, IMAGE_SCALE));
        } else {
            addImage(new BodyImage(RAT_IMAGE_LEFT, IMAGE_SCALE));
        }
    }


    //Called every game loop tick from Level2.update().
    //Handles random direction changes, boundary bouncing, and death timer.

    public void update() {
        // If dying, wait for death animation to finish then mark ready to remove
        if (dying) {
            if (System.currentTimeMillis() - dyingStartTime >= DEATH_DISPLAY_DURATION) {
                readyToRemove = true;
            }
            return;
        }

        if (caught) return;

        Vec2 pos = getPosition();
        Vec2 vel = getLinearVelocity();
        long now = System.currentTimeMillis();

        // Randomly change direction every ~2 seconds
        if (now - lastDirectionChange > DIRECTION_CHANGE_INTERVAL) {
            direction = random.nextBoolean() ? 1f : -1f;
            facingRight = direction > 0;
            updateSpriteDirection();
            lastDirectionChange = now;
        }

        // Bounce off patrol boundaries
        if (pos.x <= LEFT_LIMIT) {
            direction = 1f;
            facingRight = true;
            updateSpriteDirection();
        }
        else if (pos.x >= RIGHT_LIMIT) {
            direction = -1f;
            facingRight = false;
            updateSpriteDirection();
        }

        // Apply movement
        setLinearVelocity(new Vec2(MOVE_SPEED * direction, vel.y));
    }

    //Called when the player successfully attacks/catches this rat.
    //Switches to the dead gif and starts the removal timer.

    public void catchRat() {
        caught = true;
        dying = true;
        dyingStartTime = System.currentTimeMillis();

        // Stop movement
        setLinearVelocity(new Vec2(0, 0));

        // Swap to dead rat gif
        removeAllImages();
        addImage(new BodyImage(DEAD_RAT_IMAGE, IMAGE_SCALE));

        System.out.println("Rat caught! Playing death animation...");
    }

    public boolean isCaught() {
        return caught;
    }

    //Returns true when the death animation has finished and this rat can be destroyed
    public boolean isReadyToRemove() {
        return readyToRemove;
    }
}
