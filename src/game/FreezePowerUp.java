package game;
import city.cs.engine.*;
import org.jbox2d.common.Vec2;


//FreezePowerUp:
//Sits on the high platform at the exit portal position.
//When the player collects it, the Rat King is frozen for 3 seconds
//the player is checked manually every tick in update().
//This avoids the grey box flash that CityEngine shows when removeAllImages() is called
//on a body that has a registered fixture (standard or ghostly).
//The body has NO fixture at all - it is image-only
//Level3.update() calls update() every tick when the power-up is available.

public class FreezePowerUp extends StaticBody {

    private static final String POWERUP_IMAGE = "data/icepower-ezgif.com-effects.gif";
    private static final float  IMAGE_SCALE   = 2.5f;

    //How long the Rat King stays frozen (ms)
    public static final long FREEZE_DURATION = 15000;

    //How close the player must be to collect the power-up (world units)
    private static final float COLLECT_RADIUS = 2f;

    //Sits beside the exit portal so the player has to walk into it
    //Offset slightly to the right so the player doesn't instantly collect on arrival
    private static final Vec2 POWERUP_POSITION = new Vec2(
            Portal.EXIT_POSITION.x + 2f,
            Portal.EXIT_POSITION.y
    );

    private Game game;
    private RatKing ratKing;
    private Portal portal; // needed to hide the exit portal marker on collection

    //the power-up is currently visible and collectable
    private boolean available = false;

    //Small delay after activation before the power-up can be collected (ms)
    //Prevents instant collection the moment the player warps to EXIT_POSITION
    private static final long COLLECT_DELAY = 1000;
    private long activatedTime = 0;

    public FreezePowerUp(World world, Game game, RatKing ratKing, Portal portal) {
        //NO fixture passed to super
        super(world);
        this.game    = game;
        this.ratKing = ratKing;
        this.portal  = portal;

        setPosition(POWERUP_POSITION);

        //Hidden at start - activated by Level3 after player warps through portal
        removeAllImages();
    }

    //Makes the power-up visible and collectable.
    //Called by Level3 when the player arrives at the exit portal platform.

    public void activate() {
        available = true;
        activatedTime = System.currentTimeMillis();
        removeAllImages();
        addImage(new BodyImage(POWERUP_IMAGE, IMAGE_SCALE));
        System.out.println("Freeze power-up is ready to collect!");
    }

    //Hides the power-up without collecting it.
    //Called by Level3 before the next portal cycle begins.

    public void deactivate() {
        available = false;
        removeAllImages();
    }

    //Called every tick by Level3.update() when available.
    //Proximity check replaces collision listener - no fixture needed.
    //A short delay after activation prevents instant collection on warp arrival.

    public void update() {
        if (!available) return;

        //Wait COLLECT_DELAY ms after appearing before it can be collected
        //This ensures the player sees the image before it disappears
        if (System.currentTimeMillis() - activatedTime < COLLECT_DELAY) return;

        Vec2 powerupPos = getPosition();
        Vec2 playerPos  = game.getPlayer().getPosition();
        float dx = playerPos.x - powerupPos.x;
        float dy = playerPos.y - powerupPos.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance <= COLLECT_RADIUS) {
            collect();
        }
    }

    //Collects the power-up: freezes the Rat King, hides this body.
    //and hides the exit portal marker.
    //No fixture

    private void collect() {
        available = false;
        removeAllImages();
        ratKing.freeze(FREEZE_DURATION);
        //Hide the exit portal marker now that the power-up has been collected
        if (portal != null) {
            portal.hideExitMarker();
        }
        System.out.println("Freeze power-up collected! Rat King frozen!");
    }

    public boolean isAvailable() {
        return available;
    }
}