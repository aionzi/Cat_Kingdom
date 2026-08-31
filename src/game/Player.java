package game;
import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import city.cs.engine.SoundClip;


// Player:

// The controllable cat knight.
// Handles movement, jumping, boundaries, and sprite animations.
// Extends Walker, so it inherits physics-based movement,
// collision handling, and velocity control from the engine.

// The Player swaps between idle, walking, and attack animations
// depending on input and state.


public class Player extends Walker {

    // Collision shape for the player
    private static final Shape playerShape = new CircleShape(2f);

    // Movement constants
    private static final float JUMP_STRENGTH = 15f;
    private static final float MOVE_SPEED    = 5f;
    static final float IMAGE_SCALE           = 4f;

    // Animation sprites
    private static final String IDLE_IMAGE          = "data/idlesprite.gif";
    private static final String IDLE_IMAGE_FLIPPED  = "data/idlesprite-rotate.gif";
    private static final String RIGHT_IMAGE         = "data/rightmovingcatsprite.gif";
    private static final String LEFT_IMAGE          = "data/leftspritemoving.gif";
    static final String ATTACK_IMAGE                = "data/GIFS AND SPRITES/catattack.gif";
    static final String FLIPPEDATTACK_IMAGE         = "data/GIFS AND SPRITES/flippedcatattack.gif";

    private static SoundClip attackSound;

    // Attack animation duration before returning to idle
    private static final long ATTACK_ANIMATION_DURATION = 600;

    // Tracks which direction the player is facing
    private boolean facingRight = true;

    // Attack state tracking
    private boolean isAttacking = false;
    private long attackStartTime = 0;

    // World boundaries to prevent the player from leaving the map
    private float minX = -30f;
    private float maxX = 40f;
    private float minY = -12f;
    private float maxY = 15f;

    public Player(World world, Vec2 startPosition) {
        super(world, new CircleShape(1f));

        // Spawn the player at the given starting position
        setPosition(startPosition);

        // Begin in idle animation
        setAnimation(IDLE_IMAGE);
    }

    // Load attack sound once when the class is first used
    static {
        try {
            attackSound = new SoundClip("data/catattacksound.wav");
            attackSound.setVolume(0.8);
        } catch (Exception e) {
            System.out.println("Sound Error" + e);
        }
    }

    // Replaces the current sprite with a new animation
    private void setAnimation(String imagePath) {
        removeAllImages();
        addImage(new BodyImage(imagePath, IMAGE_SCALE));
    }

    // Updates the direction the player is facing
    private void updateFacingDirection(boolean shouldFaceRight) {
        facingRight = shouldFaceRight;
    }


    // Attack animation logic

    // Called when the player presses the Down arrow.
    // Plays the attack animation and sound, then automatically
    // returns to idle after ATTACK_ANIMATION_DURATION ms.

    public void playAttackAnimation(boolean muted) {
        isAttacking = true;
        attackStartTime = System.currentTimeMillis();

        if (attackSound != null && !muted) {
            attackSound.play();
        }

        if (facingRight) {
            setAnimation(ATTACK_IMAGE);
        } else {
            setAnimation(FLIPPEDATTACK_IMAGE);
        }
    }

    // Checks if the attack animation should end and return to idle
    public void updateAttackAnimation() {
        if (isAttacking) {
            if (System.currentTimeMillis() - attackStartTime >= ATTACK_ANIMATION_DURATION) {
                isAttacking = false;

                if (facingRight) {
                    setAnimation(IDLE_IMAGE);
                } else {
                    setAnimation(IDLE_IMAGE_FLIPPED);
                }
            }
        }
    }


    // Movement controls

    // Movement is disabled during attack animations to prevent
    // sliding while attacking.
    //

    public void moveRight() {
        if (isAttacking) return;

        Vec2 velocity = getLinearVelocity();
        Vec2 pos = getPosition();

        updateFacingDirection(true);
        setAnimation(RIGHT_IMAGE);

        if (pos.x < maxX) {
            setLinearVelocity(new Vec2(MOVE_SPEED, velocity.y));
        } else {
            setLinearVelocity(new Vec2(0, velocity.y));
        }
    }

    public void moveLeft() {
        if (isAttacking) return;

        Vec2 velocity = getLinearVelocity();
        Vec2 pos = getPosition();

        updateFacingDirection(false);
        setAnimation(LEFT_IMAGE);

        if (pos.x > minX) {
            setLinearVelocity(new Vec2(-MOVE_SPEED, velocity.y));
        } else {
            setLinearVelocity(new Vec2(0, velocity.y));
        }
    }

    // Stops horizontal movement and returns to idle animation
    public void stopHorizontalMovement() {
        Vec2 velocity = getLinearVelocity();
        setLinearVelocity(new Vec2(0, velocity.y));

        if (!isAttacking) {
            if (facingRight) {
                setAnimation(IDLE_IMAGE);
            } else {
                setAnimation(IDLE_IMAGE_FLIPPED);
            }
        }
    }

    // Jump only if not already falling too fast
    public void jump() {
        Vec2 velocity = getLinearVelocity();

        // Prevents double-jumping while falling
        if (velocity.y > -5) {
            setLinearVelocity(new Vec2(velocity.x, JUMP_STRENGTH));
        }
    }


    // Boundary enforcement

    // Prevents the player from leaving the playable area.
    // If the player hits a boundary, their position and velocity
    // are corrected to keep them inside the world.

    public void enforceBoundaries() {
        Vec2 pos = getPosition();
        Vec2 vel = getLinearVelocity();

        float x  = pos.x;
        float y  = pos.y;
        float vx = vel.x;
        float vy = vel.y;

        boolean needsCorrection = false;

        if (x < minX) {
            x = minX; vx = 0; needsCorrection = true;
        } else if (x > maxX) {
            x = maxX; vx = 0; needsCorrection = true;
        }

        if (y < minY) {
            y = minY; vy = 0; needsCorrection = true;
        } else if (y > maxY) {
            y = maxY; vy = 0; needsCorrection = true;
        }

        if (needsCorrection) {
            setPosition(new Vec2(x, y));
            setLinearVelocity(new Vec2(vx, vy));
        }
    }


    // Getters

    public boolean isFacingRight()        { return facingRight; }
    public boolean isAttacking()          { return isAttacking; }
    public static float getMoveSpeed()    { return MOVE_SPEED; }
    public static float getJumpStrength() { return JUMP_STRENGTH; }


    // Setters

    public void setScreenBoundaries(float minX, float maxX, float minY, float maxY) {
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
    }
}
