package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.object.level.ActiveLevelObjectMotionManager;

import java.util.List;

/** Drives objects that are solid for the players; the players' terrain collision looks for their tops here. */
public interface MovingSolidMotionManager<E extends MovingSolidLevelObject> extends ActiveLevelObjectMotionManager<E> {
    default List<E> getMovingSolids() {
        return getActiveInstances();
    }
}
