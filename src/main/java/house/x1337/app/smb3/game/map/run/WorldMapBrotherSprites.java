package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;

/**
 * The brothers of a run drawn on the map, one sprite each, moved and animated from the run's patrol. The sprite faces
 * left and is mirrored when the brother faces right.
 */
public final class WorldMapBrotherSprites implements GameRenderer {
    static final String NODE_NAME = "WorldMapBrothers";
    static final String SPRITE_PATH = "sprites/map/brother/frame_%d.png";

    @Getter
    private final Node node = new Node(NODE_NAME);
    private final Map<WorldMapBrother, Node> sprites = new LinkedHashMap<>();
    private final Texture[] frames;
    private final ScreenPixelGrid screenPixelGrid;
    private final WorldMapRun run;
    private final float z;

    public WorldMapBrotherSprites(
        final AssetManager assetManager,
        final ScreenPixelGrid screenPixelGrid,
        final WorldMapRun run,
        final float z
    ) {
        this.screenPixelGrid = screenPixelGrid;
        this.run = run;
        this.z = z;
        frames = new Texture[] {
            loadTexture(assetManager, SPRITE_PATH.formatted(0)),
            loadTexture(assetManager, SPRITE_PATH.formatted(1))
        };
        for (final WorldMapBrother brother : run.getPatrol().activeBrothers()) {
            final Geometry geometry = fromTexture(assetManager, frames[0], new Dimensions(NODE_NAME, 1, 1));
            geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
            final Node sprite = new Node(NODE_NAME);
            sprite.attachChild(geometry);
            node.attachChild(sprite);
            sprites.put(brother, sprite);
        }
        update();
    }

    public void update() {
        final int rows = run.getWorldMap().getDimensions().rows();
        for (final Map.Entry<WorldMapBrother, Node> entry : sprites.entrySet()) {
            final WorldMapBrother brother = entry.getKey();
            final Node sprite = entry.getValue();
            if (brother.isDefeated()) {
                sprite.removeFromParent();
                continue;
            }
            final Coordinates pixel = brother.getPixel();
            final boolean mirrored = brother.getFacing() == RIGHT;
            final float x = (float) pixel.x() / TILE_SPRITE_SIZE + (mirrored ? 1 : 0);
            final float y = rows - (float) (pixel.y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE;
            screenPixelGrid.place(sprite, x, y, z);
            sprite.setLocalScale(mirrored ? -1 : 1, 1, 1);
            final Geometry geometry = (Geometry) sprite.getChild(0);
            geometry.getMaterial().setTexture("ColorMap", frames[run.getPatrol().frameOf(brother)]);
        }
    }
}
