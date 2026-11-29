package house.x1337.app.smb3.game.object.level.dispenser.motion;

import house.x1337.app.smb3.game.object.level.ActiveLevelObjectMotionManager;
import house.x1337.app.smb3.game.object.level.dispenser.base.DispenserLevelObject;

/**
 * Drives the dispensers. A dispenser is never deleted off screen: it keeps its rhythm until the scene is rebuilt. Its
 * first tick only brings it into the scene, as for an enemy.
 */
public interface DispenserMotionManager<D extends DispenserLevelObject> extends ActiveLevelObjectMotionManager<D> {
    @Override
    default void update() {
        for (final D dispenser : getActiveInstances()) {
            if (dispenser.isSpawnedIntoScene()) {
                dispenser.motionUpdate();
            } else {
                dispenser.spawnIntoScene();
            }
        }
    }

    @Override
    default boolean updatesLast() {
        return true;
    }

    @Override
    default void reset() {
        getActiveInstances().clear();
    }

    default void spawn(final D dispenser) {
        getActiveInstances().add(dispenser);
    }
}
