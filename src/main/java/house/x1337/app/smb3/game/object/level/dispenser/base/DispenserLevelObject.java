package house.x1337.app.smb3.game.object.level.dispenser.base;

import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;

/**
 * An invisible level object that sends other objects into the level on a rhythm of its own, such as a pipe that keeps
 * dispensing Goombas. Nothing touches it: it is never hit, never hurts a player and is not swept by the level
 * completion.
 */
public interface DispenserLevelObject extends ActiveLevelObject {
    void motionUpdate();
    boolean isSpawnedIntoScene();
    void setSpawnedIntoScene(boolean spawnedIntoScene);

    default void spawnIntoScene() {
        setSpawnedIntoScene(true);
    }

    @Override
    default AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(getPosition(), new DimensionsPixels(BODY_SIZE_PIXELS, BODY_SIZE_PIXELS));
    }

    @Override
    default boolean isCollidable() {
        return false;
    }

    @Override
    default void onCollisionWith(final LevelScenePlayer player) {
        // Nothing: a dispenser is not there to be touched.
    }
}
