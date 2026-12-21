package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import java.util.OptionalInt;

import static house.x1337.app.smb3.game.map.run.WorldMapPoofSprite.FRAMES;
import static house.x1337.app.smb3.game.map.run.WorldMapPoofSprite.FRAME_PATH;

/** The lock a cleared fortress opens, shown until it goes up in a puff of smoke two cells wide and high. */
public final class WorldMapLockBustSprite implements GameRenderer {
    static final String NAME = "WorldMapLockBust";
    static final String PUFF_NAME = "WorldMapLockBustPuff";

    @Getter
    private final Node node = new Node(NAME);
    private final WorldMapLockBust lockBust;
    private final Geometry lock;
    private final Texture[] frames = new Texture[FRAMES];
    private final Geometry puff;

    /**
     * @param lock the lock's own picture, the size of the map
     */
    public WorldMapLockBustSprite(
        final AssetManager assetManager,
        final ScreenPixelGrid screenPixelGrid,
        final WorldMapLockBust lockBust,
        final Geometry lock,
        final int rows,
        final float puffZ
    ) {
        this.lockBust = lockBust;
        this.lock = lock;
        for (int frame = 0; frame < FRAMES; frame++) {
            frames[frame] = loadTexture(assetManager, FRAME_PATH.formatted(frame));
        }
        final Coordinates cell = lockBust.getCell();
        puff = fromTexture(assetManager, frames[0], new Dimensions(PUFF_NAME, 2, 2));
        screenPixelGrid.place(puff, cell.x() - 0.5f, rows - 1 - cell.y() - 0.5f, puffZ);
        node.attachChild(lock);
        node.attachChild(puff);
        update();
    }

    public void update() {
        lock.setCullHint(lockBust.showsTheLock() ? CullHint.Inherit : CullHint.Always);
        final OptionalInt frame = lockBust.getPuffFrame();
        puff.setCullHint(frame.isPresent() ? CullHint.Inherit : CullHint.Always);
        frame.ifPresent(index -> puff.getMaterial().setTexture("ColorMap", frames[index]));
    }
}
