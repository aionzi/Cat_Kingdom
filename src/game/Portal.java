package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;

//Appears at a random position in Level 3 for 3 seconds.
//When the player touches it, they warp to the exit portal position
//(high up on a platform) where a freeze power-up awaits.
//After disappearing (timeout or used), it reappears at a new random location after 10 seconds.
//IMPORTANT - no collision listener is used here. Instead, proximity
//to the player is checked manually every tick in update(). This avoids
//the grey box flash that CityEngine shows when removeAllImages() is called
//on a body that has a registered fixture (standard or ghostly).
//The body has NO fixture at all - it is image-only.
//Lifecycle managed by Level3.update().

public class Portal extends StaticBody {

    // Placeholder image - replace with your actual portal sprite
    private static final String PORTAL_IMAGE = "data/purpleportal.gif";
    private static final float IMAGE_SCALE = 8f;

    // How long the portal stays visible before disappearing (ms)
    private static final long VISIBLE_DURATION = 5000;

    // How long before the portal reappears after disappearing (ms)
    public static final long RESPAWN_COOLDOWN = 5000;

    // Fixed exit portal position - high platform where the power-up sits
    public static final Vec2 EXIT_POSITION = new Vec2(0f, 8f);

    // How close the player must be to trigger the warp (world units)
    private static final float WARP_RADIUS = 2.5f;

    // Spawn boundaries - TOP HALF of screen only so portal doesn't block Rat King
    private static final float MIN_X = -15f;
    private static final float MAX_X = 15f;
    private static final float MIN_Y =  1f;  // top half starts here
    private static final float MAX_Y =  6f;  // keep below exit platform

    private Game game;

    // A second image-only body shown at the exit position when the player warps in
    // Gives visual feedback of where the player arrived
    private StaticBody exitPortalMarker;

    // Timestamps
    private long spawnTime;

    // States
    private boolean used    = false; // Player warped through it
    private boolean expired = false; // Timed out without being used
    private boolean active  = true;  // Currently visible

    public Portal(World world, Game game) {
        // NO fixture passed to super - image-only body, no grey box ever
        super(world);
        this.game = game;

        // Create the exit portal marker at the high platform - hidden until player warps
        exitPortalMarker = new StaticBody(world);
        exitPortalMarker.setPosition(EXIT_POSITION);
        // Hidden at start

        respawnAtRandom();
    }

    //Moves the portal to a new random position in the top half of the screen
    //and reactivates it. Called on first spawn and after each respawn cooldown.

    public void respawnAtRandom() {
        float x = MIN_X + (float)(Math.random() * (MAX_X - MIN_X));
        float y = MIN_Y + (float)(Math.random() * (MAX_Y - MIN_Y));
        setPosition(new Vec2(x, y));

        removeAllImages();
        addImage(new BodyImage(PORTAL_IMAGE, IMAGE_SCALE));

        spawnTime = System.currentTimeMillis();
        used    = false;
        expired = false;
        active  = true;

        System.out.println("Portal appeared at (" + x + ", " + y + ")");
    }

    //Warps the player to the exit portal position and shows the exit portal marker.
    //Called from update() when the player is within WARP_RADIUS.

    private void warpPlayer() {
        active = false;
        used   = true;

        game.getPlayer().setPosition(EXIT_POSITION);
        game.getPlayer().setLinearVelocity(new Vec2(0, 0));

        // Hide entry portal - no fixture = no grey box
        removeAllImages();

        // Show exit portal marker at the high platform
        exitPortalMarker.removeAllImages();
        exitPortalMarker.addImage(new BodyImage(PORTAL_IMAGE, IMAGE_SCALE));

        System.out.println("Player warped to exit portal!");
    }

    //Hides the exit portal marker.
    //Called by Level3 when the player collects the freeze power-up.

    public void hideExitMarker() {
        exitPortalMarker.removeAllImages();
    }

    //destroys the exit portal marker along with this portal.
    //Called by Level3.cleanup().
    public void destroyAll() {
        if (exitPortalMarker != null) exitPortalMarker.destroy();
        destroy();
    }

    //Called every tick by Level3.update().
    //Checks proximity to player (replaces collision listener) and handles timeout.
    public void update() {
        if (!active) return;

        // Proximity check - replaces collision listener, no fixture needed
        Vec2 portalPos = getPosition();
        Vec2 playerPos = game.getPlayer().getPosition();
        float dx = playerPos.x - portalPos.x;
        float dy = playerPos.y - portalPos.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance <= WARP_RADIUS) {
            warpPlayer();
            return;
        }

        // Timeout check
        long elapsed = System.currentTimeMillis() - spawnTime;
        if (elapsed >= VISIBLE_DURATION) {
            active  = false;
            expired = true;
            removeAllImages();
            System.out.println("Portal timed out.");
        }
    }

    //Returns true when this portal is done and respawn cooldown should begin
    public boolean isReadyForRespawn() {
        return used || expired;
    }

    public boolean isActive() {
        return active;
    }

    public boolean wasUsed() {
        return used;
    }
}