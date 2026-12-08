package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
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
 * brothers' sprites, sit half a layer step above Active Map Objects, under the player; a panel flipping over sits just
 * above the top layer.
 */
@Getter
public final class WorldMapScene implements GameRenderer {
    public static final String NODE_NAME = "WorldMap";
    static final String NPC_GEOMETRY_NAME = "WorldMapNonPlayableCharacters";

    private final WorldMapPicture picture = new WorldMapPicture();
    private WorldMapBrotherSprites brotherSprites;
    private WorldMapPanelFlipSprite panelFlipSprite;

    public Node build(final AssetManager assetManager, final WorldMapRun run) {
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
        brotherSprites = new WorldMapBrotherSprites(assetManager, run, topZ + Z_STEP_BETWEEN_LAYERS / 2);
        node.attachChild(brotherSprites.getNode());
        final float flipZ = topZ + Z_STEP_BETWEEN_LAYERS / 4;
        panelFlipSprite = run.getPanelFlip()
            .map(flip -> new WorldMapPanelFlipSprite(assetManager, flip, dimensions.rows(), flipZ))
            .orElse(null);
        if (panelFlipSprite != null) {
            node.attachChild(panelFlipSprite.getGeometry());
        }
        return node;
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
