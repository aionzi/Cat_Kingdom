package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;

//ThrownRat:
//A projectile created when the player throws a caught rat at the Rat King in Level 3.
//Travels in a straight horizontal line (no arc) in the direction the player faces.
//On contact with the RatKing: deals 10 XP damage and stops there.
//On contact with anything else (ground/platforms): destroyed immediately.
//If it travels past the screen boundary without hitting anything: destroyed by Level3.update().

public class ThrownRat extends DynamicBody {

    private static final Shape SHAPE = new BoxShape(0.4f, 0.4f);
    private static final String IMAGE = "data/GIFS AND SPRITES/ratsmall.gif";
    private static final String IMAGE_FLIPPED = "data/GIFS AND SPRITES/ratsmall-rotate.gif"; // placeholder - replace with your rat sprite

    private static final float IMAGE_SCALE = 1.5f;
    private static final float THROW_SPEED = 18f;
    private static int throwCount = 0;


    // Screen boundary - destroy the rat if it travels past this x distance
    private static final float BOUNDARY_X = 35f;

    // Reference to the Rat King so we can deal damage on contact
    private RatKing ratKing;

    // Whether this projectile has already hit the Rat King
    private boolean hitRatKing = false;

    // Whether this projectile has hit something else and should be removed
    private boolean shouldRemove = false;

    // Direction so we can check the correct boundary
    private boolean facingRight;
    public static void resetThrowCount() { throwCount = 0; }
    public static int getThrowCount() { return throwCount; }

    public ThrownRat(World world, Vec2 startPosition, boolean facingRight, RatKing ratKing) {
        super(world, SHAPE);
        throwCount++;
        this.ratKing = ratKing;
        this.facingRight = facingRight;

        float offset = facingRight ? 2f : -2f;
        setPosition(new Vec2(startPosition.x + offset, startPosition.y));
        if (facingRight) {
            addImage(new BodyImage(IMAGE, IMAGE_SCALE));
        } else {
            addImage(new BodyImage(IMAGE_FLIPPED, IMAGE_SCALE));
        }

        //Straight horizontal throw - no vertical arc
        float vx = facingRight ? THROW_SPEED : -THROW_SPEED;
        setLinearVelocity(new Vec2(vx, 0f));

        //Disable gravity so it travels in a straight line
        setGravityScale(0f);

        //Collision detection
        addCollisionListener(new CollisionListener() {
            @Override
            public void collide(CollisionEvent e) {
                if (shouldRemove || hitRatKing) return;

                if (e.getOtherBody() == ratKing) { // Hit the Rat King - deal damage
                    hitRatKing = true;
                    ratKing.ratThrowHit();
                    setLinearVelocity(new Vec2(0f, 0f));
                    System.out.println("Rat throw hit the Rat King! -10 XP");
                    // Schedule removal after a short pause so the hit is visible
                    shouldRemove = true;

                } else if (!(e.getOtherBody() instanceof Player)) {
                    shouldRemove = true;
                }
            }
        });
    }



    //Called every tick by Level3.update().
    //Returns true when this projectile should be destroyed and removed from the list.

    public boolean shouldBeRemoved() {
        if (shouldRemove) return true;

        // Destroy if it has travelled past the screen boundary
        Vec2 pos = getPosition();
        if (facingRight && pos.x > BOUNDARY_X) return true;
        if (!facingRight && pos.x < -BOUNDARY_X) return true;

        return false;
    }
}
