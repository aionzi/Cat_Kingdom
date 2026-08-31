package game;
import city.cs.engine.WorldView;
import org.jbox2d.common.Vec2;

//
// LevelTransitionZoom:

// Handles the dramatic zoom-in / zoom-out camera animation
// used between levels.
//
// The animation has three phases:
//
//   ZOOM_IN  — camera zooms toward the player at end of level
//   HOLD     — screen turns fully white (cut-point for loading)
//   ZOOM_OUT — camera zooms back out into the next level
//
// Game drives this by calling update() every ~16 ms from a Swing Timer.
// GameView reads getOverlayAlpha() to paint the white flash overlay.
//
// Usage from Game:
//   zoom.startZoomIn(playerPos, () -> {
//       loadNextLevel();
//       zoom.startZoomOut(playerPos, () -> resumeGameplay());
//   });
//
// This class only controls camera movement + overlay alpha.
// Game decides when to load levels and when to resume gameplay.


public class LevelTransitionZoom {


    //  ZOOM CONSTANTS (pixels per metre)


    // Default zoom used during normal gameplay (WorldView default = 20 px/m)
    public static final float ZOOM_DEFAULT = 20f;

    // Maximum zoom reached during the zoom-in (roughly 3.5x closer)
    public static final float ZOOM_IN_TARGET = 70f;


    //  TIMING (milliseconds)


    // Duration of the zoom-in animation
    private static final long ZOOM_IN_DURATION_MS  = 1200;

    // Time to hold at full zoom while the screen is white
    // (Game loads the next level during this moment)
    private static final long HOLD_DURATION_MS     = 400;

    // Duration of the zoom-out animation
    private static final long ZOOM_OUT_DURATION_MS = 900;


    //  STATE


    public enum Phase { IDLE, ZOOM_IN, HOLD, ZOOM_OUT }

    private Phase phase      = Phase.IDLE;  // Current animation phase
    private long  phaseStart = 0;           // Timestamp when phase began

    // World-space position the camera should centre on
    private Vec2 targetPos = new Vec2(0, 0);

    // Callback fired when zoom-in + hold complete (best moment to load next level)
    private Runnable onZoomInDone  = null;

    // Callback fired when zoom-out completes (gameplay resumes)
    private Runnable onZoomOutDone = null;

    // White overlay alpha [0..1] used by GameView to paint the flash
    private float overlayAlpha = 0f;

    // The WorldView camera being controlled
    private final WorldView view;


    //  CONSTRUCTOR


    public LevelTransitionZoom(WorldView view) {
        this.view = view;
    }


    //  PUBLIC API


    // Starts the zoom-in animation toward worldPos
    public void startZoomIn(Vec2 worldPos, Runnable onComplete) {
        targetPos    = worldPos;
        onZoomInDone = onComplete;
        phase        = Phase.ZOOM_IN;
        phaseStart   = System.currentTimeMillis();
        overlayAlpha = 0f;

        System.out.println("[Zoom] ZOOM_IN started → target " + worldPos);
    }

    // Starts the zoom-out animation after the next level is loaded
    public void startZoomOut(Vec2 worldPos, Runnable onComplete) {
        targetPos     = worldPos;
        onZoomOutDone = onComplete;
        phase         = Phase.ZOOM_OUT;
        phaseStart    = System.currentTimeMillis();

        // Begin fully white and fully zoomed in
        overlayAlpha = 1f;
        applyCamera(ZOOM_IN_TARGET, targetPos);

        System.out.println("[Zoom] ZOOM_OUT started → target " + worldPos);
    }

    // True while any animation is active
    public boolean isAnimating() { return phase != Phase.IDLE; }

    // Returns current phase
    public Phase getPhase() { return phase; }

    // Returns white overlay alpha [0..1] for GameView
    public float getOverlayAlpha() { return overlayAlpha; }


    //  UPDATE — called every ~16 ms by Game's zoomTickTimer


    public void update() {
        if (phase == Phase.IDLE) return;

        long elapsed = System.currentTimeMillis() - phaseStart;

        switch (phase) {
            case ZOOM_IN  -> tickZoomIn(elapsed);
            case HOLD     -> tickHold(elapsed);
            case ZOOM_OUT -> tickZoomOut(elapsed);
            default       -> {}
        }
    }


    //  PHASE HANDLERS


    // Handles the zoom-in animation
    private void tickZoomIn(long elapsed) {

        float t    = clamp((float) elapsed / ZOOM_IN_DURATION_MS);
        float zoom = lerp(ZOOM_DEFAULT, ZOOM_IN_TARGET, easeInCubic(t));

        applyCamera(zoom, targetPos);

        // Fade in white overlay during last 25% of zoom-in
        overlayAlpha = t > 0.75f ? (t - 0.75f) / 0.25f : 0f;

        // Transition to HOLD phase
        if (elapsed >= ZOOM_IN_DURATION_MS) {
            applyCamera(ZOOM_IN_TARGET, targetPos);
            overlayAlpha = 1f;
            phase        = Phase.HOLD;
            phaseStart   = System.currentTimeMillis();

            System.out.println("[Zoom] → HOLD phase");

            // Fire callback to load next level
            if (onZoomInDone != null) {
                onZoomInDone.run();
                onZoomInDone = null;
            }
        }
    }

    // Handles the HOLD phase (full white screen)
    private void tickHold(long elapsed) {

        overlayAlpha = 1f; // stay fully white

        // If HOLD expires without zoom-out being triggered, reset cleanly
        if (elapsed >= HOLD_DURATION_MS) {
            if (phase == Phase.HOLD) {
                phase        = Phase.IDLE;
                overlayAlpha = 0f;
                resetCamera();

                System.out.println("[Zoom] HOLD timed out — going IDLE");
            }
        }
    }

    // Handles the zoom-out animation
    private void tickZoomOut(long elapsed) {

        float t    = clamp((float) elapsed / ZOOM_OUT_DURATION_MS);
        float zoom = lerp(ZOOM_IN_TARGET, ZOOM_DEFAULT, easeOutCubic(t));

        applyCamera(zoom, targetPos);

        // Fade out white overlay during first half of zoom-out
        overlayAlpha = t < 0.50f ? 1f - (t / 0.50f) : 0f;

        // End zoom-out
        if (elapsed >= ZOOM_OUT_DURATION_MS) {
            applyCamera(ZOOM_DEFAULT, targetPos);
            overlayAlpha = 0f;
            phase        = Phase.IDLE;

            System.out.println("[Zoom] ZOOM_OUT complete");

            if (onZoomOutDone != null) {
                onZoomOutDone.run();
                onZoomOutDone = null;
            }
        }
    }


    //  CAMERA HELPERS


    // Applies zoom + centre in one atomic call
    private void applyCamera(float zoom, Vec2 worldPos) {
        view.setView(worldPos, zoom);
    }

    // Restores default zoom without snapping to origin
    private void resetCamera() {
        view.setView(targetPos, ZOOM_DEFAULT);
    }


    //  MATH UTILITIES


    // Linear interpolation
    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    // Ease-in cubic curve (slow → fast)
    private static float easeInCubic(float t) {
        return t * t * t;
    }

    // Ease-out cubic curve (fast → slow)
    private static float easeOutCubic(float t) {
        float u = 1f - t;
        return 1f - u * u * u;
    }

    // Clamp to [0..1]
    private static float clamp(float t) {
        return Math.max(0f, Math.min(1f, t));
    }
}
