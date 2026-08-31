package game;
import city.cs.engine.*;
import org.jbox2d.common.Vec2;

//RatKing:
//The boss enemy in Level 3.
//Has 100 XP (health points).

//- Close contact attack from player reduces XP by 5.
// - Throwing a caught rat at the RatKing reduces XP by 10.
// - Touching the player deals 5 health damage with a cooldown so it doesn't drain instantly.
// - Can be frozen by the freeze power-up for 3 seconds, swapping to a frozen image.
// Moves slowly back and forth across the arena, facing the direction it is moving.

public class RatKing extends Walker {

    // Shape and images - separate gifs for left and right movement
    private static final Shape RAT_KING_SHAPE = new BoxShape(2f, 2f);
    private static final String RAT_KING_IMAGE_LEFT  = "data/Rat.gif";
    private static final String RAT_KING_IMAGE_RIGHT = "data/flippedkingrat.gif";
    // Placeholder frozen image - replace with your actual frozen Rat King sprite
    private static final String RAT_KING_IMAGE_FROZEN = "data/frozen_rat_LEFT.gif";
    private static final float IMAGE_SCALE = 6f;

    // Starting XP (health)
    private static final int MAX_XP = 100;
    private int currentXP = MAX_XP;

    // Movement
    private static final float MOVE_SPEED = 1.5f;
    private float direction = -1f; // starts moving left

    // Patrol boundaries
    private static final float LEFT_LIMIT  = -12f;
    private static final float RIGHT_LIMIT =  12f;

    // Contact damage dealt to player on collision
    private static final int CONTACT_DAMAGE = 5;

    // Cooldown between contact damage hits so the player isn't drained instantly (ms)
    private static final long DAMAGE_COOLDOWN = 1500;
    private long lastContactDamageTime = 0;

    // Tracks current facing direction to avoid redundant image swaps
    private boolean facingRight = false;

    // Whether the boss has been defeated
    private boolean defeated = false;

    // Freeze state - set by FreezePowerUp, cleared after freezeDuration elapses
    private boolean frozen = false;
    private long freezeStartTime = 0;
    private long freezeDuration = 0;

    // Reference to game so contact collision can call damagePlayer()
    private Game game;

    private Sensor detectionSensor;
    private boolean playerInRange = false;


    public RatKing(World world, Game game) {
        super(world, RAT_KING_SHAPE);
        this.game = game;

        // Spawn in centre of the arena
        setPosition(new Vec2(-10f, -8f));

        // Start facing left (direction = -1f)
        addImage(new BodyImage(RAT_KING_IMAGE_LEFT, IMAGE_SCALE));

        //detection radius
        Shape detectionArea = new CircleShape(16f);
        detectionSensor = new Sensor(this, detectionArea);

        detectionSensor.addSensorListener(new SensorListener() {
            @Override
            public void beginContact(SensorEvent e) {
                if (e.getContactBody() instanceof Player) {
                    playerInRange = true;
                }
            }

            @Override
            public void endContact(SensorEvent e) {
                if (e.getContactBody() instanceof Player) {
                    playerInRange = false;
                }
            }
        });

        // Collision listener: damages the player on contact
        addCollisionListener(new CollisionListener() {
            @Override
            public void collide(CollisionEvent e) {
                if (defeated) return;

                // Only damage if we hit the player
                if (e.getOtherBody() == game.getPlayerSprite()) {
                    long now = System.currentTimeMillis();
                    if (now - lastContactDamageTime >= DAMAGE_COOLDOWN) {
                        lastContactDamageTime = now;
                        game.damagePlayer(CONTACT_DAMAGE);
                        System.out.println("Rat King touched the cat! -5 health");
                    }
                }
            }
        });
    }

    private void followPlayer(Player player) {
        if (!playerInRange || frozen || defeated) {
            return;
        }

        Vec2 myPos = getPosition();
        Vec2 playerPos = player.getPosition();

        float dir = playerPos.x > myPos.x ? 1 : -1;

        // Move toward the player
        setLinearVelocity(new Vec2(dir * MOVE_SPEED * 1.8f, getLinearVelocity().y));

        if (dir > 0 && !facingRight) {
            facingRight = true;
            removeAllImages();
            addImage(new BodyImage(RAT_KING_IMAGE_RIGHT, IMAGE_SCALE));
        }
        else if (dir < 0 && facingRight) {
            facingRight = false;
            removeAllImages();
            addImage(new BodyImage(RAT_KING_IMAGE_LEFT, IMAGE_SCALE));
        }
    }


    //Called every tick from Level3.update().
    //Moves the Rat King back and forth and updates the gif to face the correct direction.
     //Does nothing if frozen - waits for freeze duration to expire then resumes.

    public void update(Player player) {
        if (defeated) return;

        // Handle freeze expiry
        if (frozen) {
            if (System.currentTimeMillis() - freezeStartTime >= freezeDuration) {
                frozen = false;
                // Restore the correct directional image after freeze ends
                removeAllImages();
                addImage(new BodyImage(facingRight ? RAT_KING_IMAGE_RIGHT : RAT_KING_IMAGE_LEFT, IMAGE_SCALE));
                System.out.println("Rat King unfrozen!");
            } else {
                // Still frozen - keep stopped
                setLinearVelocity(new Vec2(0, 0));
                return;
            }
        }

        if (playerInRange) {
            followPlayer(game.getPlayer());
            return;
        }

        Vec2 pos = getPosition();
        Vec2 vel = getLinearVelocity();

        // Bounce at patrol boundaries
        if (pos.x <= LEFT_LIMIT) {
            direction = 1f;
        } else if (pos.x >= RIGHT_LIMIT) {
            direction = -1f;
        }

        setLinearVelocity(new Vec2(MOVE_SPEED * direction, vel.y));


    }

    //Freezes the Rat King for the given duration (ms).
    //Swaps to the frozen image and stops movement.
    //Called by FreezePowerUp when the player collects it.

    public void freeze(long durationMs) {
        if (defeated) return;
        frozen = true;
        freezeStartTime = System.currentTimeMillis();
        freezeDuration = durationMs;
        setLinearVelocity(new Vec2(0, 0));
        removeAllImages();
        addImage(new BodyImage(RAT_KING_IMAGE_FROZEN, IMAGE_SCALE));
        System.out.println("Rat King frozen for " + (durationMs / 5000) + " seconds!");
    }

    //called when the player lands a close-contact melee attack (down arrow).
    //Reduces XP by 5.

    public void meleeHit() {
        applyDamage(5);
        System.out.println("Melee hit on Rat King! XP remaining: " + currentXP);
    }

    //Called when the player throws a caught rat at the Rat King.
    //Reduces XP by 10.

    public void ratThrowHit() {
        applyDamage(7);
        System.out.println("Rat throw hit on Rat King! XP remaining: " + currentXP);
    }

    //Applies damage to the Rat King and checks for defeat.
    private void applyDamage(int amount) {
        currentXP -= amount;
        if (currentXP <= 0) {
            currentXP = 0;
            defeated = true;
            setLinearVelocity(new Vec2(0, 0));
            removeAllImages();
            System.out.println("RAT KING DEFEATED!");
        }
    }

    // Getters
    public int getCurrentXP() {
        return currentXP;
    }

    public int getMaxXP() {
        return MAX_XP;
    }

    public boolean isDefeated() {
        return defeated;
    }

    public boolean isFrozen() {
        return frozen;
    }
}