package house.x1337.app.smb3.game.map.run;

import com.jme3.scene.Spatial;

/** Shows a {@link WorldMapClearEffect} on its Level's cell, then the tile's {@link ClearedPanel}. */
public interface WorldMapClearEffectSprite {
    Spatial getSpatial();
    void update();
}
