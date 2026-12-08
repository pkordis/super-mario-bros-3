package house.x1337.app.smb3.jme3.core;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Spatial;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.camera.LevelSceneHorizontalScroll;
import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.function.DoubleSupplier;

import static house.x1337.app.smb3.GameConstants.FRUSTUM;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;

@Slf4j
@Getter
@Prototype
@RequiredArgsConstructor
public class CameraState extends BaseAppState {
    private final DoubleSupplier vibrationProvider = getBean(LevelSceneVibration.class)::getCameraOffsetUnits;
    private final Target<Spatial> target = new Target<>();
    private final Clipping clipping = new Clipping();
    private final Vector3f position = new Vector3f();
    private final Vector3f shakenPosition = new Vector3f();
    private Camera camera3D;
    private int pendingColumns;
    private int pendingRows;
    private ViewMargins pendingMargins;
    private float lastAspect;

    @Setter
    private DoubleSupplier verticalScrollProvider;
    @Setter
    private LevelSceneHorizontalScroll horizontalScroll;

    @Override
    protected void initialize(final Application app) {
        setId("CameraState");
        camera3D = initializeCamera(app.getCamera());

        if (app instanceof final GameEngine gameEngine) {
            gameEngine.getFlyByCamera().setEnabled(false);
            gameEngine.getFlyByCamera().unregisterInput();
            log.info("Default fly-by camera removed");
        } else {
            throw new IllegalStateException("CameraState requires GameEngine instances");
        }

        applyPendingBounds();
    }

    @Override
    public void update(final float timePerFrame) {
        // Reapply the orthographic frustum every frame to counteract jME3's
        // automatic resize (which adjusts the frustum when the AwtPanel
        // dimensions change, shrinking the visible area).
        // Use the viewport sub-region dimensions (not full window) so that
        // the frustum matches the actual visible rectangle on screen.
        final float viewportWidth = (camera3D.getViewPortRight() - camera3D.getViewPortLeft()) * camera3D.getWidth();
        final float viewportHeight = (camera3D.getViewPortTop() - camera3D.getViewPortBottom()) * camera3D.getHeight();
        final float aspect = viewportWidth / viewportHeight;
        if (aspect != lastAspect) {
            lastAspect = aspect;
            camera3D.setFrustum(
                -1000.0f,
                1000.0f,
                -aspect * FRUSTUM,
                aspect * FRUSTUM,
                FRUSTUM,
                -FRUSTUM
            );
            applyPendingBounds();
        }

        final Vector3f translation = target.getLocalTranslation();
        // X follows the target node, inside the level's scroll window when one is set. Y may be driven independently
        // by a vertical-scroll provider (see setVerticalScrollProvider) so that
        // horizontal levels can lock the camera to the bottom instead of
        // tracking the player node on every jump (the free vertical scroll
        // mode is off). When neither is set the camera follows the target on
        // both axes, as the world map does.
        final float targetY = verticalScrollProvider != null
            ? (float) verticalScrollProvider.getAsDouble()
            : translation.y;
        final Vector2f positionVector = clipping.clamp(followedX(translation.x), targetY);

        // Snap directly to the nearest screen-pixel boundary - no lag.
        // 1 screen pixel = (2 × frustum) / viewportHeight game-units.
        final float pixelSize = (2.0f * FRUSTUM) / viewportHeight;
        position.set(
            round(positionVector.x / pixelSize) * pixelSize,
            round(positionVector.y / pixelSize) * pixelSize,
            FRUSTUM
        );

        // The screen shake is applied here, OUTSIDE the level-bounds clamp above and after the
        // pixel snap, because it is a raw per-frame scroll offset, applied downstream of the
        // camera's scrolling and its limits.
        // Folding it into the vertical-scroll provider instead would let clipping.clamp swallow it
        // in a horizontal level, whose view is pinned to the bottom of the clamp range. The offset
        // is a whole number of pixels, so it keeps the snapped position pixel-exact. It is
        // deliberately kept out of `position`, so the active-object region and anything else reading
        // the camera's logical location do not jitter with it.
        final float vibrationOffset = (float) vibrationProvider.getAsDouble();
        camera3D.setLocation(shakenPosition.set(position.x, position.y + vibrationOffset, position.z));
    }

    public void setTarget(final Spatial spatial) {
        target.setValue(spatial);
        if (horizontalScroll != null) {
            horizontalScroll.reset();
        }
    }

    private float followedX(final float targetX) {
        if (horizontalScroll == null) {
            return targetX;
        }
        if (!clipping.isClipping()) {
            return horizontalScroll.follow(targetX, -Float.MAX_VALUE, Float.MAX_VALUE);
        }
        return horizontalScroll.follow(targetX, clipping.getMinimum().x, clipping.getMaximum().x);
    }

    /**
     * Stops following the target and keeps the camera where the target is now, until the next
     * {@link #setTarget(Spatial)}. Going into a pipe holds the camera this way for the whole entry,
     * so a short walk into a side pipe does not scroll the screen.
     */
    public void hold() {
        target.setValue(null);
    }

    /**
     * Constrains the camera so it can never scroll beyond the level
     * boundaries. The viewport edges are clamped to [0, levelWidth] on X
     * and [0, levelHeight] on Y, meaning the level's lower-left corner
     * always aligns with (0,0) and no black area is ever visible.
     *
     * <p>When the level is smaller than the viewport in a given axis, the
     * camera is locked to the center of that axis so the level content is
     * centered and no scrolling is allowed.
     *
     * @param columns level width in game-units (tile columns)
     * @param rows    level height in game-units (tile rows)
     */
    public void setLevelSceneBounds(
        final int columns,
        final int rows
    ) {
        pendingColumns = columns;
        pendingRows = rows;
        pendingMargins = null;
        if (camera3D == null) {
            return;
        }
        final float vpWidth = (camera3D.getViewPortRight() - camera3D.getViewPortLeft()) * camera3D.getWidth();
        final float vpHeight = (camera3D.getViewPortTop() - camera3D.getViewPortBottom()) * camera3D.getHeight();
        final float aspect = vpWidth / vpHeight;
        final float halfViewWidth = aspect * FRUSTUM;
        final float halfViewHeight = FRUSTUM;

        final float minX;
        final float maxX;
        if (columns <= halfViewWidth * 2) {
            // Level narrower than viewport — lock to center
            minX = columns / 2.0f;
            maxX = columns / 2.0f;
        } else {
            minX = halfViewWidth;
            maxX = columns - halfViewWidth;
        }

        final float minY;
        final float maxY;
        if (rows <= halfViewHeight * 2) {
            // Level shorter than viewport — lock to center
            minY = rows / 2.0f;
            maxY = rows / 2.0f;
        } else {
            minY = halfViewHeight;
            maxY = rows - halfViewHeight;
        }

        clipping.setMinimum(new Vector2f(minX, minY));
        clipping.setMaximum(new Vector2f(maxX, maxY));

        log.info("""
            Camera bounds set to level dimensions:
            [ SET ] :LevelSize       >> {}×{} tiles
            [ SET ] :ClippingMin     >> ({}, {})
            [ SET ] :ClippingMax     >> ({}, {})""",
            columns, rows, minX, minY, maxX, maxY
        );
    }

    /**
     * Constrains the camera to a scene widened by margins on its left, right and top, which a frame drawn over the
     * screen's edges covers. A scene that, with its margins, is narrower or shorter than the view is held at its left
     * or top edge rather than centred, so it always starts at the frame's inner corner.
     *
     * @param columns scene width in game-units (tile columns)
     * @param rows    scene height in game-units (tile rows)
     * @param margins how far past the scene the camera may look
     */
    public void setFramedBounds(
        final int columns,
        final int rows,
        final ViewMargins margins
    ) {
        pendingColumns = columns;
        pendingRows = rows;
        pendingMargins = margins;
        if (camera3D == null) {
            return;
        }
        final float vpWidth = (camera3D.getViewPortRight() - camera3D.getViewPortLeft()) * camera3D.getWidth();
        final float vpHeight = (camera3D.getViewPortTop() - camera3D.getViewPortBottom()) * camera3D.getHeight();
        final float halfViewWidth = vpWidth / vpHeight * FRUSTUM;
        final float minX = halfViewWidth - margins.left();
        final float maxX = max(minX, columns + margins.right() - halfViewWidth);
        final float maxY = rows + margins.top() - FRUSTUM;
        final float minY = min(FRUSTUM, maxY);
        clipping.setMinimum(new Vector2f(minX, minY));
        clipping.setMaximum(new Vector2f(maxX, maxY));
        log.info(
            "Camera bounds set to a framed {} x {} scene: ({}, {}) to ({}, {})",
            columns,
            rows,
            minX,
            minY,
            maxX,
            maxY
        );
    }

    private void applyPendingBounds() {
        if (pendingColumns <= 0 || pendingRows <= 0) {
            return;
        }
        if (pendingMargins != null) {
            setFramedBounds(pendingColumns, pendingRows, pendingMargins);
        } else {
            setLevelSceneBounds(pendingColumns, pendingRows);
        }
    }

    /**
     * The region of the level currently worth simulating for dynamic objects — the visible camera
     * frustum expanded by {@code marginPixels} on every side — expressed in sprite-pixel space.
     * Objects whose bounds fall outside this window can skip their per-tick update and collision
     * work, so off-screen objects lie dormant.
     * The margin keeps objects live slightly beyond the edge so they are already moving when they
     * scroll into view.
     *
     * <p>The camera lives in game-units with Y up; this converts its half-extents to sprite-pixel
     * space (Y down, one tile = {@code TILE_SPRITE_SIZE} px) using the same
     * {@code pixelY = (rows - gameY) * 16} mapping as {@code PlayerPosition.toTileUnitBased}. Level
     * height comes from {@code pendingRows}, set by {@link #setLevelSceneBounds(int, int)}.
     *
     * @param marginPixels activation margin added to each edge, in sprite-pixels
     * @return the activation window as an {@link AxisAlignedBoundingBox}, or an empty box at the origin before the
     *         camera is initialized
     */
    public AxisAlignedBoundingBox getActiveObjectRegion(final int marginPixels) {
        if (camera3D == null) {
            return new AxisAlignedBoundingBox(0, 0, 0, 0);
        }
        final double halfWidthUnits = camera3D.getFrustumRight();
        final double halfHeightUnits = camera3D.getFrustumTop();

        final double leftPixels = (position.x - halfWidthUnits) * TILE_SPRITE_SIZE - marginPixels;
        final double rightPixels = (position.x + halfWidthUnits) * TILE_SPRITE_SIZE + marginPixels;
        // Y inverts: the top of the screen (largest game-unit Y) is the smallest sprite-pixel Y.
        final double topPixels = (pendingRows - (position.y + halfHeightUnits)) * TILE_SPRITE_SIZE - marginPixels;
        final double bottomPixels = (pendingRows - (position.y - halfHeightUnits)) * TILE_SPRITE_SIZE + marginPixels;

        return new AxisAlignedBoundingBox(leftPixels, topPixels, rightPixels, bottomPixels);
    }

    public boolean isBelowVisibleBottom(final PlayerPosition playerPosition) {
        final double levelBottomPixels = (double) getPendingRows() * TILE_SPRITE_SIZE;
        final double viewBottomPixels = getActiveObjectRegion(0).bottom();
        return playerPosition.getY() >= max(levelBottomPixels, viewBottomPixels);
    }

    private Camera initializeCamera(final Camera camera) {
        final float vpWidth = (camera.getViewPortRight() - camera.getViewPortLeft()) * camera.getWidth();
        final float vpHeight = (camera.getViewPortTop() - camera.getViewPortBottom()) * camera.getHeight();
        final float aspect = vpWidth / vpHeight;
        camera.setParallelProjection(true);
        camera.setFrustum(
            -1000.0f,
            1000.0f,
            -aspect * FRUSTUM,
            aspect * FRUSTUM,
            FRUSTUM,
            -FRUSTUM
        );
        camera.setLocation(new Vector3f(0.0f, 0.0f, 0.0f));
        log.info("""
            2D camera initialized:
            [ SET ] :CameraDistanceFrustum     >> {}""",
            FRUSTUM
        );
        return camera;
    }

    @Override
    protected void cleanup(final Application app) {
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }

    @NoArgsConstructor
    static class Target<E extends Spatial> {
        @Getter
        private E value;
        private Vector3f aux = new Vector3f();

        public void setValue(final E value) {
            if (value == null && this.value != null) {
                this.aux = this.value.getLocalTranslation().clone();
            }
            this.value = value;
        }

        public Vector3f getLocalTranslation() {
            return this.value == null ? aux : value.getLocalTranslation();
        }
    }
}
