package house.x1337.app.smb3.game.engine;

import com.jme3.app.Application;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Texture2D;
import com.jme3.util.BufferUtils;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.area.MovingAreaMeshes;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimator;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.sprite.LevelObjectPictures;
import house.x1337.app.smb3.game.sprite.SpriteSet;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.GameRenderer;

import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.game.engine.fade.FadingEngine.BACKGROUND;
import static house.x1337.app.smb3.game.level.area.MovingAreaMeshes.MOVING_GEOMETRY_SUFFIX;

public interface GameEngineRenderer extends Application, GameRenderer {
    default void renderLevelTiles(final Node cameraTarget) {
        final GameEngine gameEngine = (GameEngine) this;
        final LevelScene levelScene = gameEngine.getLevelScene();
        if (levelScene == null) {
            return;
        }
        final List<LevelScene.LevelSceneLayer> layers = levelScene.getLayersBottomToTop();
        final LevelSceneDimensions dimensions = levelScene.getDimensions();

        positionCameraTarget(levelScene, cameraTarget, dimensions);

        final MovingAreaMeshes movingAreaMeshes = new MovingAreaMeshes();
        final MovingArea movingArea = levelScene.getMovingArea() != null
            && levelScene.getMovingArea().fitsIn(dimensions) ? levelScene.getMovingArea() : null;
        for (final LevelScene.LevelSceneLayer layer : layers) {
            final Geometry layerGeometry = bakeLayerGeometry(layer, dimensions);
            layerGeometry.setLocalTranslation(0, 0, layer.getType().getZ());
            layerGeometry.setUserData(BACKGROUND, true);
            gameEngine.getRootNode().attachChild(layerGeometry);
            if (movingArea != null && movingAreaMeshes.moves(layer.getType())) {
                // The moving part shares the layer's material, and so its texture, and slides behind the static part
                final Geometry movingGeometry = new Geometry(
                    layerGeometry.getName() + MOVING_GEOMETRY_SUFFIX,
                    movingAreaMeshes.ofTheArea(dimensions, movingArea)
                );
                movingGeometry.setMaterial(layerGeometry.getMaterial());
                movingGeometry.setQueueBucket(RenderQueue.Bucket.Transparent);
                movingGeometry.setLocalTranslation(0, 0, movingAreaMeshes.depthOf(layer.getType()));
                movingGeometry.setUserData(BACKGROUND, true);
                layerGeometry.setMesh(movingAreaMeshes.aroundTheArea(dimensions, movingArea));
                gameEngine.getRootNode().attachChild(movingGeometry);
            }
        }

        final List<LevelSceneObjectAnimator<AnimatableLevelObject>> animators = getBean(Animator.Registry.class)
            .getLevelSceneObjectAnimators();
        final Geometry interactiveObjectlayerGeometry = getLayerGeometry(INTERACTIVE_OBJECTS);
        gameEngine
            .enqueue(() -> animators.forEach(animator ->
                animator.registerLevel(
                    interactiveObjectlayerGeometry,
                    dimensions
                )
            )
        );
    }

    default Geometry getLayerGeometry(final LevelSceneLayerType layer) {
        return findLayerGeometry(layer)
            .orElseThrow(() -> new IllegalStateException("No geometry found for layer: " + layer.getLayerName()));
    }

    /** @return the layer's baked geometry, empty before the level's layers are rendered */
    default Optional<Geometry> findLayerGeometry(final LevelSceneLayerType layer) {
        final GameEngine gameEngine = (GameEngine) this;
        final Spatial spatial = gameEngine.getRootNode().getChild(layer.getLayerName());
        return spatial instanceof final Geometry geometry ? Optional.of(geometry) : Optional.empty();
    }

    /**
     * Bakes a single layer's tiles into a {@code (columns × TILE_SPRITE_SIZE)} by
     * {@code (rows × TILE_SPRITE_SIZE)} RGBA texture and wraps it in a level-sized {@link Quad}.
     * Empty or non-renderable cells become fully transparent pixels. A tile standing for a level object with a
     * picture is drawn with that picture, in the run's sprite set ({@link LevelObjectPictures}).
     */
    private Geometry bakeLayerGeometry(
        final LevelScene.LevelSceneLayer layer,
        final LevelSceneDimensions dimensions
    ) {
        final Tile[][] tiles = layer.getTiles();
        // jme3 expects the ByteBuffer in bottom-to-top row order, so imgRow 0 = bottom of image =
        // bottom of the level = tile row (rows - 1), sprite pixel row (TILE_SPRITE_SIZE - 1).
        final int imageWidth = dimensions.columns() * TILE_SPRITE_SIZE;
        final int imageHeight = dimensions.rows() * TILE_SPRITE_SIZE;
        final ByteBuffer buffer = BufferUtils.createByteBuffer(imageWidth * imageHeight * 4);
        final Map<Tile, int[]> pixelsByTile = new IdentityHashMap<>();

        for (int imgRow = 0; imgRow < imageHeight; imgRow++) {
            final int tileRow = dimensions.rows() - 1 - (imgRow / TILE_SPRITE_SIZE);
            final int spritePixelRow = TILE_SPRITE_SIZE - 1 - (imgRow % TILE_SPRITE_SIZE);
            for (int imgCol = 0; imgCol < imageWidth; imgCol++) {
                final int tileCol = imgCol / TILE_SPRITE_SIZE;
                final int spritePixelCol = imgCol % TILE_SPRITE_SIZE;
                final Tile tile = tiles[tileRow][tileCol];
                if (tile.isRenderable()) {
                    final int[] pixels = pixelsByTile.computeIfAbsent(tile, this::bakedPixelsOf);
                    final int argb = pixels[spritePixelRow * TILE_SPRITE_SIZE + spritePixelCol];
                    buffer.put((byte) ((argb >> 16) & 0xFF));
                    buffer.put((byte) ((argb >> 8) & 0xFF));
                    buffer.put((byte) (argb & 0xFF));
                    buffer.put((byte) ((argb >> 24) & 0xFF));
                } else {
                    // Empty or non-renderable tile: a fully transparent pixel
                    buffer.put((byte) 0).put((byte) 0).put((byte) 0).put((byte) 0);
                }
            }
        }
        final Texture2D texture = toTexture(buffer, new DimensionsPixels(imageWidth, imageHeight));
        final Material material = new Material(getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        material.setTexture("ColorMap", texture);
        material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        // Layers overlap in depth; rely on the back-to-front transparent sort for ordering rather
        // than the depth buffer, so overlapping transparent quads blend instead of z-rejecting.
        material.getAdditionalRenderState().setDepthWrite(false);
        material.getAdditionalRenderState().setDepthTest(false);

        final Geometry geometry = new Geometry(layer.getName(), dimensions.toQuad());
        geometry.setMaterial(material);
        geometry.setQueueBucket(RenderQueue.Bucket.Transparent);
        return geometry;
    }

    private int[] bakedPixelsOf(final Tile tile) {
        final LevelObjectPictures pictures = getBean(LevelObjectPictures.class);
        final SpriteSet spriteSet = getBean(SpriteSet.class);
        if (pictures == null) {
            return tile.getArgbData();
        }
        return pictures
            .pixelsFor(tile, spriteSet != null && spriteSet.isFortress())
            .orElseGet(tile::getArgbData);
    }

    private void positionCameraTarget(
        final LevelScene levelScene,
        final Node cameraTarget,
        final LevelSceneDimensions dimensions
    ) {
        final float startX;
        final float startY;
        final Coordinates renderingStarter = levelScene.getRenderingStarter();
        if (renderingStarter != null) {
            startX = renderingStarter.x();
            startY = (dimensions.rows() - 1) - renderingStarter.y();
        } else {
            startX = dimensions.columns() / 2.0F;
            startY = dimensions.rows() / 2.0F;
        }
        cameraTarget.setLocalTranslation(startX, startY, 0);
    }
}
