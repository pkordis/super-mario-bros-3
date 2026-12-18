package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.util.GameRenderer;

import java.util.OptionalInt;

/**
 * The puff of smoke over a cleared Level tile, two cells wide and high and centred on the tile, then the tile's
 * {@link ClearedPanel}. The puff is drawn over the player's badge; the picture sits where the tile is.
 */
public final class WorldMapPoofSprite implements GameRenderer, WorldMapClearEffectSprite {
    public static final String FRAME_PATH = "sprites/map/level/poof/frame_%d.png";
    public static final int FRAMES = 5;
    static final String NAME = "WorldMapPoof";
    static final String PANEL_NAME = "WorldMapPoofPanel";

    private final Node node = new Node(NAME);
    private final WorldMapPoof poof;
    private final Texture[] frames = new Texture[FRAMES];
    private final Geometry puff;
    private final Geometry panel;

    public WorldMapPoofSprite(
        final AssetManager assetManager,
        final ScreenPixelGrid screenPixelGrid,
        final WorldMapPoof poof,
        final int rows,
        final float puffZ,
        final float panelZ
    ) {
        this.poof = poof;
        for (int frame = 0; frame < FRAMES; frame++) {
            frames[frame] = loadTexture(assetManager, FRAME_PATH.formatted(frame));
        }
        final Coordinates cell = poof.getLevel().getCell();
        puff = fromTexture(assetManager, frames[0], new Dimensions(NAME, 2, 2));
        screenPixelGrid.place(puff, cell.x() - 0.5f, rows - 1 - cell.y() - 0.5f, puffZ);
        panel = fromTexture(
            assetManager,
            loadTexture(assetManager, poof.getClearedPanel().path()),
            new Dimensions(PANEL_NAME, 1, 1)
        );
        screenPixelGrid.place(panel, cell.x(), rows - 1 - cell.y(), panelZ);
        node.attachChild(puff);
        node.attachChild(panel);
        update();
    }

    @Override
    public Spatial getSpatial() {
        return node;
    }

    @Override
    public void update() {
        final OptionalInt frame = poof.getFrame();
        puff.setCullHint(frame.isPresent() ? CullHint.Inherit : CullHint.Always);
        frame.ifPresent(index -> puff.getMaterial().setTexture("ColorMap", frames[index]));
        panel.setCullHint(poof.isOver() ? CullHint.Inherit : CullHint.Always);
    }
}
