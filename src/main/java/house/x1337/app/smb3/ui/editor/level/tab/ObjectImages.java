package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyTilesAssembler;
import lombok.RequiredArgsConstructor;

import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;

/** Each object stamp assembled into one image, once per stamp instance. */
@RequiredArgsConstructor
public final class ObjectImages {
    private final Map<ObjectStamp, BufferedImage> images = new IdentityHashMap<>();
    private final EnemyTilesAssembler enemyTilesAssembler;

    public BufferedImage of(final ObjectStamp stamp) {
        return images.computeIfAbsent(stamp, enemyTilesAssembler::assemble);
    }
}
