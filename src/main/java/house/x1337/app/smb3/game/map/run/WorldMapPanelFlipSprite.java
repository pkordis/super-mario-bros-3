package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import java.util.OptionalInt;

/** The card flipping over a cleared panel, then the panel's initial, on the panel's cell. */
public final class WorldMapPanelFlipSprite implements GameRenderer, WorldMapClearEffectSprite {
    static final String FRAME_PATH = "sprites/map/level/flip/frame_%d.png";
    static final String NAME = "WorldMapPanelFlip";

    @Getter
    private final Geometry geometry;
    private final WorldMapPanelFlip flip;
    private final Texture[] frames;
    private final Texture panel;

    public WorldMapPanelFlipSprite(
        final AssetManager assetManager,
        final ScreenPixelGrid screenPixelGrid,
        final WorldMapPanelFlip flip,
        final int rows,
        final float z
    ) {
        this.flip = flip;
        frames = new Texture[] {
            loadTexture(assetManager, FRAME_PATH.formatted(0)),
            loadTexture(assetManager, FRAME_PATH.formatted(1))
        };
        panel = loadTexture(assetManager, flip.getClearedPanel().path());
        geometry = fromTexture(assetManager, frames[0], new Dimensions(NAME, 1, 1));
        final Coordinates cell = flip.getLevel().getCell();
        screenPixelGrid.place(geometry, cell.x(), rows - 1 - cell.y(), z);
        update();
    }

    @Override
    public Spatial getSpatial() {
        return geometry;
    }

    @Override
    public void update() {
        final OptionalInt frame = flip.getFrame();
        if (frame.isPresent()) {
            show(frames[frame.getAsInt()]);
        } else if (flip.isOver()) {
            show(panel);
        } else {
            geometry.setCullHint(CullHint.Always);
        }
    }

    private void show(final Texture texture) {
        geometry.setCullHint(CullHint.Inherit);
        geometry.getMaterial().setTexture("ColorMap", texture);
    }
}
