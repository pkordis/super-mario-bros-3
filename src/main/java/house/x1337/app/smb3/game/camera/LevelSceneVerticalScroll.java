package house.x1337.app.smb3.game.camera;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.FRUSTUM;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.LOCKED;
import static java.lang.Math.clamp;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;

/**
 * The player-driven vertical camera scroll of a level scene, by its {@link VerticalScrollMode}: bottom-locked (moves
 * only for a flight or a vine, then eases back down and locks), free (always keeps the player in the band) or locked
 * (holds the starting view). The view starts on the rendering starter's row, or at the bottom. See
 * {@code kb/camera.md}, "Vertical scroll modes".
 *
 * <p>Values are in game units (tiles, Y-up), the space the camera and the tiles live in.
 */
@Getter
@Prototype
public final class LevelSceneVerticalScroll {
    /** Upward scrolling is capped at 3 px/frame. */
    private static final float MAX_UP_PER_TICK = 3.0f / TILE_SPRITE_SIZE;
    private static final float BAND_TOP_FRACTION = 3.0f / 15;
    private static final float BAND_BOTTOM_FRACTION = 5.5f / 15; // 0.367
    private static final float EPSILON = 1.0e-4f;

    private final int rows;
    private final float minCameraY;
    private final float maxCameraY;
    private final float halfViewHeight;

    /** Highest the player may sit above the camera centre before it scrolls up. */
    private final float bandHighOffset;
    /** Lowest the player may sit above the camera centre before it scrolls down. */
    private final float bandLowOffset;
    private final VerticalScrollMode mode;

    private float cameraY;
    private float previousCameraY;
    private float interpolatedCameraY;

    public LevelSceneVerticalScroll(final LevelScene levelScene) {
        final int rows = levelScene.getDimensions().rows();
        this.rows = rows;
        final float halfViewHeight = FRUSTUM;
        final float viewHeight = 2.0f * halfViewHeight;
        final float minY;
        final float maxY;
        if (rows <= halfViewHeight * 2.0f) {
            minY = rows / 2.0f;
            maxY = rows / 2.0f;
        } else {
            minY = halfViewHeight;
            maxY = rows - halfViewHeight;
        }
        this.minCameraY = minY;
        this.maxCameraY = max(minY, maxY);
        this.halfViewHeight = halfViewHeight;
        this.bandHighOffset = halfViewHeight - BAND_TOP_FRACTION * viewHeight;
        this.bandLowOffset = halfViewHeight - BAND_BOTTOM_FRACTION * viewHeight;
        this.mode = levelScene.getVerticalScrollMode() == null ? FREE : levelScene.getVerticalScrollMode();
        final float startY = startingCameraY(levelScene.getRenderingStarter());
        this.cameraY = startY;
        this.previousCameraY = startY;
        this.interpolatedCameraY = startY;
    }

    private float startingCameraY(final Coordinates renderingStarter) {
        if (renderingStarter == null || renderingStarter.y() < 0) {
            return minCameraY;
        }
        return clamp(rows - renderingStarter.y() - 1 + halfViewHeight, minCameraY, maxCameraY);
    }

    /**
     * Advances the scroll by one simulation tick and returns the resulting
     * camera centre Y (game-units, Y-up).
     *
     * @param playerCenter      the player's world Y position
     * @param freeScrollOverride {@code true} while flying or climbing — the
     *                           override that unlocks vertical scrolling
     * @return the new camera centre Y
     */
    public float update(final float playerCenter, final boolean freeScrollOverride) {
        // Remember the pre-tick value so the render loop can interpolate the
        // camera centre between ticks (see interpolate) — mirroring the way the
        // player node's visual position is interpolated. Without this the camera
        // Y would step once per simulation tick while the node moves smoothly
        // every render frame, making the player jitter vertically whenever the
        // camera actually scrolls (raccoon flight / falling).
        previousCameraY = cameraY;

        if (mode == LOCKED) {
            return cameraY;
        }
        // Bottom-locked scrolling stays at the bottom unless an override is active or the scroll has not yet eased
        // back down to it
        final boolean freeScrolling = mode == FREE || freeScrollOverride || cameraY > minCameraY + EPSILON;
        if (!freeScrolling) {
            cameraY = minCameraY;
            return cameraY;
        }

        // Keep the player inside the vertical dead-zone band.
        float desiredY = getDesiredY(playerCenter);
        cameraY = clamp(desiredY, minCameraY, maxCameraY);
        return cameraY;
    }

    /**
     * Keeps the camera where the last tick left it, with nothing to ease across between render frames. The player
     * calls this at the start of every tick, before any of its early returns, so a tick that ends before
     * {@link #update} (a power-up or suit-loss transition, a death, a pipe, any other pause) holds the camera still
     * instead of replaying the previous tick's move on every tick.
     */
    public void hold() {
        previousCameraY = cameraY;
    }

    /** Moves the view up from outside the player's band, as the fanfare does, never past the level's top. */
    public void scrollUp(final int pixels) {
        cameraY = min(cameraY + (float) pixels / TILE_SPRITE_SIZE, maxCameraY);
    }

    /** @return the view's top line, in sprite pixels down from the level's top */
    public int getViewTop() {
        return round((rows - cameraY - halfViewHeight) * TILE_SPRITE_SIZE);
    }

    /**
     * Interpolates the camera centre Y between the previous and current
     * simulation ticks, in lockstep with the player node's visual interpolation.
     * Called once per render frame with the same {@code alpha} the node uses, so
     * both camera axes advance together and the view stays smooth above 60&nbsp;Hz.
     *
     * @param alpha fraction into the current tick, in {@code [0, 1]}
     * @return the interpolated camera centre Y (game-units, Y-up)
     */
    public float interpolate(final double alpha) {
        interpolatedCameraY = previousCameraY + (float) ((cameraY - previousCameraY) * alpha);
        return interpolatedCameraY;
    }

    /**
     * Puts the camera straight at {@code centreY}, with no easing in from where it was, as a level junction sets
     * the vertical scroll outright.
     *
     * <p>The centre is first moved, as little as needed, so that {@code playerY} sits inside the dead-zone band:
     * once the camera is above the bottom lock the band applies on the next {@link #update}, and a player outside it
     * would make the view jump on that tick. The result is then kept inside the level. When that leaves the camera
     * above the bottom, it scrolls freely until it is back down, as after any other free scroll.
     *
     * @param centreY the camera centre wanted, in game units (Y-up)
     * @param playerY where the player's top will be when this scroll next updates, in game units (Y-up)
     * @return the new camera centre Y
     */
    public float snapTo(final float centreY, final float playerY) {
        final float keepsPlayerInBand = clamp(centreY, playerY - bandHighOffset, playerY - bandLowOffset);
        cameraY = clamp(keepsPlayerInBand, minCameraY, maxCameraY);
        previousCameraY = cameraY;
        interpolatedCameraY = cameraY;
        return cameraY;
    }

    private float getDesiredY(float playerCenter) {
        final float offset = playerCenter - cameraY; // how far above centre the player sits
        float desiredY = cameraY;
        if (offset > bandHighOffset) {
            desiredY = playerCenter - bandHighOffset; // player too high → scroll up
        } else if (offset < bandLowOffset) {
            desiredY = playerCenter - bandLowOffset; // player too low → scroll down
        }

        // Upward scroll is capped at 3 px/frame; the downward return is not.
        if (desiredY > cameraY) {
            desiredY = min(desiredY, cameraY + MAX_UP_PER_TICK);
        }
        return desiredY;
    }
}
