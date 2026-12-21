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
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.util.function.DoubleSupplier;

import static house.x1337.app.smb3.GameConstants.FRUSTUM;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;

@Data
@Slf4j
@Prototype
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CameraState extends BaseAppState {
    private final DoubleSupplier vibrationProvider = getBean(LevelSceneVibration.class)::getCameraOffsetUnits;
    private final Target<Spatial> target = new Target<>();
    private final Clipping clipping = new Clipping();
    private final Vector3f position = new Vector3f();
    private final Vector3f shakenPosition = new Vector3f();
    private Camera camera3D;
    private ScreenPixelGrid screenPixelGrid;
    private DoubleSupplier horizontalScrollProvider;
    private DoubleSupplier verticalScrollProvider;
    private LevelSceneHorizontalScroll horizontalScroll;
    private ViewMargins pendingMargins;
    private float lastAspect;
    private int pendingColumns;
    private int pendingRows;

    @Override
    protected void initialize(final Application app) {
        setId("CameraState");
        camera3D = initializeCamera(app.getCamera());

        if (app instanceof final GameEngine gameEngine) {
            screenPixelGrid = gameEngine.getScreenPixelGrid();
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
        // The camera and every moving sprite share one screen-pixel grid
        screenPixelGrid.fitViewportHeight(viewportHeight);
    }

    /**
     * Places the camera on its target and scroll providers as they stand. The game calls it once a frame, after the
     * frame's sprites are placed, so the camera never shows a sprite from a frame it has not caught up with.
     */
    public void placeOnTarget() {
        final Vector3f translation = target.getLocalTranslation();
        // Each axis comes from its scroll provider when one is set, else from the target node (the world map).
        final float targetY = verticalScrollProvider != null
            ? (float) verticalScrollProvider.getAsDouble()
            : translation.y;
        // A scene that scrolls by itself drives X as well, and the target is not followed at all
        final float targetX = horizontalScrollProvider != null
            ? (float) horizontalScrollProvider.getAsDouble()
            : followedX(translation.x);
        final Vector2f positionVector = clipping.clamp(targetX, targetY);
        position.set(screenPixelGrid.snap(positionVector.x), screenPixelGrid.snap(positionVector.y), FRUSTUM);

        // The shake goes on after the clamp and the snap, and stays out of the logical position. See
        // kb/code-notes/CameraState.md, "Screen shake".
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

    /** Fixes the camera at a point, in game units, until other scroll providers are set. */
    public void lockAt(final float cameraX, final float cameraY) {
        horizontalScrollProvider = () -> cameraX;
        verticalScrollProvider = () -> cameraY;
    }

    /**
     * Keeps the view inside the level. An axis on which the level is smaller than the view is centred and fixed.
     *
     * @param columns level width in game units (tile columns)
     * @param rows    level height in game units (tile rows)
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
     * The view widened by {@code marginPixels} on every side, in level pixels: where active objects are simulated.
     * An empty box at the origin before the camera exists.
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

    public int getViewWidthPixels() {
        if (camera3D == null) {
            return VIEWPORT_TILES_X * TILE_SPRITE_SIZE;
        }
        return round(camera3D.getFrustumRight() * 2 * TILE_SPRITE_SIZE);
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
