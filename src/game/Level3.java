package game;

import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import java.util.ArrayList;
import java.util.Iterator;


// Level 3 – The Rat King Boss Fight

// This is the final level of the game.
// No time limit — the only objective is to defeat the Rat King.

// The player can:
//   Perform melee attacks up close (-5 XP to boss)
//   Throw caught rats from Level 2 (-10 XP to boss)
//   Use the Freeze Power-Up to immobilise the Rat King temporarily
//   Eat fish to restore health

// The Rat King has 100 XP. When it reaches 0, the level ends.

// This level introduces:
//   A boss AI with chasing behaviour
//   A portal system with respawn cooldowns
//   A freeze mechanic that temporarily disables the boss
//   Throwable projectiles (rats)


public class Level3 implements Level {

    // Distance required for a melee hit to connect
    private static final float MELEE_RANGE = 3.5f;

    private World world;   // Physics world for Level 3
    private Game  game;    // Reference to the main Game controller

    private GroundBuilder   groundBuilder;    // Builds the brick floor
    private PlatformBuilder platformBuilder;  // Builds neon platforms

    private FoodCollectible foodCollectible;  // Fish collectible
    private RatKing         ratKing;          // The boss enemy
    private BackgroundMusic music;            // Level 3 soundtrack

    // Decorative scenery objects
    private StaticBody trashDecoration;
    private StaticBody lampostDecoration;
    private StaticBody binbagsDecoration;
    private StaticBody lampost2Decoration;

    // Portal and freeze power-up system
    private Portal portal;
    private long portalDisappearedTime = 0;
    private boolean waitingToRespawn = false;

    private StaticBody exitPlatform;          // Platform used after portal teleport
    private FreezePowerUp freezePowerUp;      // Ice power-up that freezes the boss

    // Thrown rats (projectiles)
    private ArrayList<ThrownRat> thrownRats = new ArrayList<>();

    // Flash effect when the player takes damage
    private static final long FLASH_DURATION = 1000;
    private boolean isFlashing = false;
    private long flashStartTime = 0;

    private boolean complete = false;         // Level completion flag

    public Level3(World world, Game game) {
        this.world = world;
        this.game  = game;
    }

    @Override
    public void start() {

        // Show the level intro popup (pauses physics until dismissed)
        LevelIntroPopup.show(
                game.getMainFrame(),
                world,
                "Level 3 – The Rat King!",
                "Objective:\n" +
                        "  Defeat the Rat King! He has 100 HP.\n\n" +
                        "How to attack:\n" +
                        "  Get close and press ↓ for a melee hit, be careful as you can get hit!  (-5 HP).\n" +
                        "  From a distance, press ↓ to throw a caught rat  (-10 HP).\n" +
                        "  You can only throw rats you collected in Level 2!\n\n" +
                        "Special move:\n" +
                        "  Find the purple portal and warp through it to reach\n" +
                        "  a hidden platform. Collect the ice power-up to freeze\n" +
                        "  the Rat King for 5 seconds — attack freely while he's frozen!\n\n" +
                        "  Eat fish to restore health. Good luck!\n\n" +
                        "Controls:\n" +
                        "  ← →   Move\n" +
                        "  ↑     Jump\n" +
                        "  ↓     Melee attack / Throw rat\n" +
                        "  Esc   Pause menu"
        );

        // Build the brick ground
        groundBuilder = new GroundBuilder(world, "data/brickfloor.png");
        groundBuilder.createGround();

        // Build neon platforms for vertical movement
        platformBuilder = new PlatformBuilder(
                world,
                "data/platforms/neon.png",
                "data/platforms/neon2.png"
        );
        platformBuilder.createPlatforms();

        // Spawn the fish collectible
        foodCollectible = new FoodCollectible(world, game);

        // Add trash, lamps, and other scenery
        createDecoration();

        // Create the exit platform used after portal teleport
        createExitPlatform();

        // Register Level 3 music with Game so volume/mute settings apply correctly
        music = new BackgroundMusic("data/LEVEL3OST.wav");
        game.setActiveMusic(music);
        music.play();

        // Create the Rat King boss
        ratKing = new RatKing(world, game);

        // Create the portal and freeze power-up
        portal        = new Portal(world, game);
        freezePowerUp = new FreezePowerUp(world, game, ratKing, portal);

        // Move the player to the starting position for the boss fight
        game.getPlayer().setPosition(new Vec2(-10f, -5f));

        System.out.println("Level 3 started! Defeat the Rat King!");
        System.out.println("Rats available to throw: " + game.getCaughtRats());
    }

    // Creates the platform the player lands on after using the portal
    private void createExitPlatform() {
        exitPlatform = new StaticBody(world, new BoxShape(2f, 0.5f));
        exitPlatform.setPosition(new Vec2(
                Portal.EXIT_POSITION.x,
                Portal.EXIT_POSITION.y - 1.5f
        ));
        exitPlatform.addImage(new BodyImage("data/platforms/neon.png", 6));
    }

    // Creates decorative objects for the boss arena
    private void createDecoration() {

        // Trash bin
        Shape trashShape = new BoxShape(1f, 2f);
        trashDecoration = new StaticBody(world);
        new GhostlyFixture(trashDecoration, trashShape);
        trashDecoration.setPosition(new Vec2(-3f, -10f));
        trashDecoration.addImage(new BodyImage("data/trashbin.png", 2f));

        // Lamp posts
        Shape lampostShape = new BoxShape(1f, 10f);

        lampostDecoration = new StaticBody(world);
        new GhostlyFixture(lampostDecoration, lampostShape);
        lampostDecoration.setPosition(new Vec2(-18f, -8.5f));
        lampostDecoration.addImage(new BodyImage("data/lampost.png", 7f));

        lampost2Decoration = new StaticBody(world);
        new GhostlyFixture(lampost2Decoration, lampostShape);
        lampost2Decoration.setPosition(new Vec2(-18f, 8.5f));
        lampost2Decoration.addImage(new BodyImage("data/lampost.png", 7f));

        // Bin bags
        Shape binbagsShape = new BoxShape(1f, 1f);
        binbagsDecoration = new StaticBody(world);
        new GhostlyFixture(binbagsDecoration, binbagsShape);
        binbagsDecoration.setPosition(new Vec2(-5f, -10f));
        binbagsDecoration.addImage(new BodyImage("data/binbags.png", 2f));
    }

    // Handles the player's attack input (melee or throwing rats)
    public void performAttack() {

        Vec2 playerPos = game.getPlayer().getPosition();
        Vec2 bossPos   = ratKing.getPosition();

        // Distance between player and boss
        float distance = (float) Math.sqrt(
                Math.pow(playerPos.x - bossPos.x, 2) +
                        Math.pow(playerPos.y - bossPos.y, 2)
        );

        // If close enough, perform melee attack
        if (distance <= MELEE_RANGE) {
            ratKing.meleeHit();
            System.out.println("Melee hit! Rat King XP: " + ratKing.getCurrentXP());

            // Otherwise, throw a rat if available
        } else if (game.getCaughtRats() > 0) {
            game.useCaughtRat();
            throwRat(playerPos);
            System.out.println("Rat thrown! Rats remaining: " + game.getCaughtRats());

        } else {
            System.out.println("Too far for melee and no rats left to throw!");
        }
    }

    // Creates a thrown rat projectile
    private void throwRat(Vec2 from) {
        boolean facingRight = game.getPlayer().isFacingRight();
        ThrownRat thrown = new ThrownRat(world, from, facingRight, ratKing);
        thrownRats.add(thrown);
    }

    // Starts the red flash effect when the player takes damage
    public void startFlash() {
        isFlashing     = true;
        flashStartTime = System.currentTimeMillis();
    }

    public boolean isPlayerFlashing() { return isFlashing; }

    @Override
    public void update() {

        // If the level is complete or paused, skip updates
        if (complete) return;
        if (game.isPaused()) return;

        // Update the Rat King's AI (movement, chasing, freezing)
        ratKing.update(game.getPlayer());

        // End the flash effect after FLASH_DURATION ms
        if (isFlashing &&
                System.currentTimeMillis() - flashStartTime >= FLASH_DURATION) {
            isFlashing = false;
        }

        // Update portal behaviour (disappear, respawn, freeze activation)
        if (portal != null) {
            portal.update();

            // Portal disappears after use
            if (portal.isReadyForRespawn() && !waitingToRespawn) {
                waitingToRespawn      = true;
                portalDisappearedTime = System.currentTimeMillis();

                // If the player used the portal, activate freeze power-up
                if (portal.wasUsed()) freezePowerUp.activate();
            }

            // Respawn portal after cooldown
            if (waitingToRespawn) {
                long elapsed = System.currentTimeMillis() - portalDisappearedTime;
                if (elapsed >= Portal.RESPAWN_COOLDOWN) {
                    waitingToRespawn = false;
                    freezePowerUp.deactivate();
                    portal.respawnAtRandom();
                }
            }
        }

        // Update freeze power-up logic
        if (freezePowerUp != null) freezePowerUp.update();

        // Update thrown rats and remove expired ones
        Iterator<ThrownRat> it = thrownRats.iterator();
        while (it.hasNext()) {
            ThrownRat tr = it.next();
            if (tr.shouldBeRemoved()) {
                tr.destroy();
                it.remove();
            }
        }

        // Check if the Rat King has been defeated
        if (!complete && ratKing.isDefeated()) {
            complete = true;
            System.out.println("YOU WIN! The Rat King has been defeated!");
        }
    }

    @Override
    public void cleanup() {

        // Stop and unload the music
        if (music != null) {
            music.stop();
            music = null;
        }

        // Destroy all gameplay objects
        if (foodCollectible != null) foodCollectible.destroy();
        if (ratKing         != null) ratKing.destroy();
        if (portal          != null) portal.destroyAll();
        if (freezePowerUp   != null) freezePowerUp.destroy();
        if (exitPlatform    != null) exitPlatform.destroy();

        // Destroy all thrown rats
        for (ThrownRat tr : thrownRats) tr.destroy();
        thrownRats.clear();

        // Destroy platforms
        if (platformBuilder != null)
            for (StaticBody p : platformBuilder.getPlatforms()) p.destroy();

        // Destroy decorations
        if (lampostDecoration  != null) lampostDecoration.destroy();
        if (lampost2Decoration != null) lampost2Decoration.destroy();
        if (trashDecoration    != null) trashDecoration.destroy();
        if (binbagsDecoration  != null) binbagsDecoration.destroy();

        // Destroy ground tiles
        if (groundBuilder != null) groundBuilder.destroyGround();

        System.out.println("Level 3 cleaned up.");
    }

    @Override
    public boolean isComplete() { return complete; }

    public RatKing getRatKing() { return ratKing; }
}
