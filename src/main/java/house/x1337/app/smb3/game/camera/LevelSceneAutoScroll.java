package house.x1337.app.smb3.game.camera;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.lang.Math.clamp;
import static java.lang.Math.floorDiv;
import static java.lang.Math.max;
import static java.lang.Math.min;

/**
 * The camera of a scene that scrolls by itself, one run long. It keeps the view's top-left corner in whole level
 * pixels (row 0 at the top) for the game's logic, and the previous tick's corner for the render frames in between.
 *
 * <ul>
 *   <li>A horizontal auto-scroll starts at the scene's left end and speeds up by one sixteenth of a pixel a tick every
 *   {@value #TICKS_PER_SPEED_STEP} ticks up to the mode's cruise speed, until the view reaches the scene's right
 *   end. The view's top is the player's vertical scroll, as in a scene the player scrolls.</li>
 *   <li>A timeline puts the view on each entry's corner on the entry's tick, and holds it after the last one.</li>
 * </ul>
 *
 * <p>The view is kept inside the scene. See {@code kb/camera.md}, "Scroll modes".
 */
@Slf4j
@Getter
@Prototype
public final class LevelSceneAutoScroll {
    public static final int VIEW_HEIGHT_PIXELS = GAME_TILES_Y * TILE_SPRITE_SIZE;
    static final int TICKS_PER_SPEED_STEP = 4;
    static final int SLOWEST_STEP_TICKS = 16;

    private final ScrollMode mode;
    private final List<CameraTimelineEntry> timeline;
    private final CameraState cameraState;
    private final LevelSceneVerticalScroll verticalScroll;
    private final int rows;
    private final int sceneWidthPixels;
    private final int sceneHeightPixels;

    private int tick;
    private int nextEntry;
    private int position16;
    private int velocity;
    private int left;
    private int top;
    private int previousLeft;
    private int previousTop;
    private float interpolatedCameraX;
    private float interpolatedCameraY;

    public LevelSceneAutoScroll(
        final LevelScene levelScene,
        final CameraState cameraState,
        final LevelSceneVerticalScroll verticalScroll
    ) {
        this.mode = levelScene.getScrollMode();
        this.cameraState = cameraState;
        this.verticalScroll = verticalScroll;
        this.rows = levelScene.getDimensions().rows();
        this.sceneWidthPixels = levelScene.getDimensions().columns() * TILE_SPRITE_SIZE;
        this.sceneHeightPixels = rows * TILE_SPRITE_SIZE;
        final CameraTimeline cameraTimeline = levelScene.getCameraTimeline();
        this.timeline = cameraTimeline == null ? List.of() : cameraTimeline.entries();
        if (mode == ScrollMode.XY_TO_TIME_FUNCTION && timeline.isEmpty()) {
            log.warn("Scene {} scrolls by a camera timeline but has none; the camera holds", levelScene.getId());
        }
        left = 0;
        top = getBottomLockedTop();
        if (!timeline.isEmpty() && timeline.getFirst().tick() == 0) {
            moveTo(timeline.getFirst());
        }
        previousLeft = left;
        previousTop = top;
        interpolate(1);
    }

    /** Moves the view on by one gameplay tick. */
    public void tick() {
        previousLeft = left;
        previousTop = top;
        if (mode.isHorizontalAuto()) {
            advanceHorizontally();
        } else {
            while (nextEntry < timeline.size() && timeline.get(nextEntry).tick() <= tick) {
                moveTo(timeline.get(nextEntry));
                nextEntry++;
            }
        }
        tick++;
    }

    /**
     * The view's horizontal speed, in sixteenths of a pixel a tick, positive rightwards. A timeline's is the slope from
     * the entry it last reached to the next one, so a view that moves a pixel every few ticks has a steady speed; a
     * view held for longer than {@value #SLOWEST_STEP_TICKS} ticks, slower than any speed, stands still.
     */
    public int getHorizontalVelocity16() {
        if (mode.isHorizontalAuto()) {
            return left >= getMaximumLeft() ? 0 : velocity;
        }
        if (nextEntry == 0 || nextEntry >= timeline.size()) {
            return 0;
        }
        final CameraTimelineEntry reached = timeline.get(nextEntry - 1);
        final CameraTimelineEntry next = timeline.get(nextEntry);
        if (next.tick() - reached.tick() > SLOWEST_STEP_TICKS) {
            return 0;
        }
        final int distance16 = (clampLeft(next.x()) - clampLeft(reached.x())) * TILE_SPRITE_SIZE;
        return Math.round((float) distance16 / (next.tick() - reached.tick()));
    }

    /** The whole pixels the view's left edge moved by in the last tick. */
    public int getHorizontalStep() {
        return left - previousLeft;
    }

    /** Keeps the view where the last tick left it, with nothing to ease across between render frames. */
    public void hold() {
        previousLeft = left;
        previousTop = top;
    }

    /**
     * Places the camera between the previous tick's view and this tick's, in game units with Y up, as the player's
     * node is placed between its two positions.
     *
     * @param alpha fraction into the current tick, in {@code [0, 1]}
     */
    public void interpolate(final double alpha) {
        final double interpolatedLeft = previousLeft + (left - previousLeft) * alpha;
        final double interpolatedTop = previousTop + (top - previousTop) * alpha;
        interpolatedCameraX = (float) ((interpolatedLeft + getViewWidthPixels() / 2.0) / TILE_SPRITE_SIZE);
        interpolatedCameraY = (float) (rows - (interpolatedTop + VIEW_HEIGHT_PIXELS / 2.0) / TILE_SPRITE_SIZE);
    }

    /** Whether the view's top comes from this auto-scroll, or else from the player's vertical scroll. */
    public boolean drivesTheVerticalAxis() {
        return !mode.isHorizontalAuto();
    }

    public int getTop() {
        return drivesTheVerticalAxis() ? top : verticalScroll.getViewTop();
    }

    public int getViewWidthPixels() {
        return cameraState.getViewWidthPixels();
    }

    public int getRight() {
        return left + getViewWidthPixels();
    }

    public int getBottom() {
        return getTop() + VIEW_HEIGHT_PIXELS;
    }

    private void advanceHorizontally() {
        final int maximumLeft = getMaximumLeft();
        if (left >= maximumLeft) {
            left = maximumLeft;
            return;
        }
        position16 += velocity;
        if (tick % TICKS_PER_SPEED_STEP == 0 && velocity < mode.getCruiseSpeed()) {
            velocity++;
        }
        left = min(floorDiv(position16, TILE_SPRITE_SIZE), maximumLeft);
    }

    private void moveTo(final CameraTimelineEntry entry) {
        left = clampLeft(entry.x());
        top = clamp(entry.y(), 0, getBottomLockedTop());
    }

    private int clampLeft(final int x) {
        return clamp(x, 0, getMaximumLeft());
    }

    private int getMaximumLeft() {
        return max(0, sceneWidthPixels - getViewWidthPixels());
    }

    private int getBottomLockedTop() {
        return max(0, sceneHeightPixels - VIEW_HEIGHT_PIXELS);
    }
}
