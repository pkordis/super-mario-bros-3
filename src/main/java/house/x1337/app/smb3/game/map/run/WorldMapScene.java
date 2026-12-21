package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Comparator;

import static house.x1337.app.smb3.GameConstants.Z_STEP_BETWEEN_LAYERS;
import static java.lang.Math.max;

/**
 * The world map's layers and NPCs as one node, each layer a single map-sized quad. The NPCs that never move, and the
 * brothers' sprites, sit half a layer step above Active Map Objects, under the player; a panel flipping over, and the
 * picture a cleared tile turns into, sit just above the top layer, and a puff of smoke over the player. A lock being
 * opened is drawn on its own, until its puff takes its place.
 */
@Getter
public final class WorldMapScene implements GameRenderer {
    public static final String NODE_NAME = "WorldMap";
    static final String NPC_GEOMETRY_NAME = "WorldMapNonPlayableCharacters";
    static final float PUFF_Z = WorldMapScreen.FRAME_Z + 2 * Z_STEP_BETWEEN_LAYERS;

    private final WorldMapPicture picture = new WorldMapPicture();
    private WorldMapBrotherSprites brotherSprites;
    private WorldMapClearEffectSprite clearEffectSprite;
    private WorldMapLockBustSprite lockBustSprite;

    public Node build(
        final AssetManager assetManager,
        final WorldMapRun run,
        final ScreenPixelGrid screenPixelGrid
    ) {
        final Node node = new Node(NODE_NAME);
        final WorldMapDimensions dimensions = run.getWorldMap().getDimensions();
        float topZ = 0;
        final WorldMapLayerType[] bottomToTop = WorldMapLayerType.values();
        Arrays.sort(bottomToTop, Comparator.comparingInt(WorldMapLayerType::getOrder));
        for (final WorldMapLayerType type : bottomToTop) {
            final Geometry layer = toGeometry(
                assetManager,
                picture.drawLayer(run, type),
                type.name(),
                dimensions
            );
            layer.setLocalTranslation(0, 0, type.getZ());
            node.attachChild(layer);
            topZ = max(topZ, type.getZ());
        }
        final Geometry npcs = toGeometry(
            assetManager, picture.drawNonPlayableCharacters(run), NPC_GEOMETRY_NAME, dimensions);
        npcs.setLocalTranslation(0, 0, topZ + Z_STEP_BETWEEN_LAYERS / 2);
        node.attachChild(npcs);
        brotherSprites = new WorldMapBrotherSprites(
            assetManager,
            screenPixelGrid,
            run,
            topZ + Z_STEP_BETWEEN_LAYERS / 2
        );
        node.attachChild(brotherSprites.getNode());
        run.getLockBust().filter(lockBust -> !lockBust.isOver()).ifPresent(lockBust -> {
            final Geometry lock = toGeometry(
                assetManager,
                picture.drawNonPlayableCharacters(run, npc -> npc.cell().equals(lockBust.getCell())),
                WorldMapLockBustSprite.NAME,
                dimensions
            );
            lock.setLocalTranslation(0, 0, npcs.getLocalTranslation().z);
            lockBustSprite = new WorldMapLockBustSprite(
                assetManager, screenPixelGrid, lockBust, lock, dimensions.rows(), PUFF_Z);
            node.attachChild(lockBustSprite.getNode());
        });
        final float flipZ = topZ + Z_STEP_BETWEEN_LAYERS / 4;
        clearEffectSprite = run.getClearEffect()
            .map(effect -> spriteOf(assetManager, screenPixelGrid, effect, dimensions.rows(), flipZ))
            .orElse(null);
        if (clearEffectSprite != null) {
            node.attachChild(clearEffectSprite.getSpatial());
        }
        return node;
    }

    private WorldMapClearEffectSprite spriteOf(
        final AssetManager assetManager,
        final ScreenPixelGrid screenPixelGrid,
        final WorldMapClearEffect effect,
        final int rows,
        final float panelZ
    ) {
        if (effect instanceof final WorldMapPoof poof) {
            return new WorldMapPoofSprite(assetManager, screenPixelGrid, poof, rows, PUFF_Z, panelZ);
        }
        return new WorldMapPanelFlipSprite(assetManager, screenPixelGrid, (WorldMapPanelFlip) effect, rows, panelZ);
    }

    private Geometry toGeometry(
        final AssetManager assetManager,
        final BufferedImage image,
        final String name,
        final WorldMapDimensions dimensions
    ) {
        final int width = image.getWidth();
        final int height = image.getHeight();
        final int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        return fromTexture(
            assetManager,
            loadTexture(pixels, new DimensionsPixels(width, height)),
            new Dimensions(name, dimensions.columns(), dimensions.rows())
        );
    }
}
