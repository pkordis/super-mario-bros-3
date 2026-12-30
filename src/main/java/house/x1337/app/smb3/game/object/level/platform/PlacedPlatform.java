package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

/** A platform spawned from an object placement of the level, and given back to it once removed. */
public interface PlacedPlatform extends MovingSolidLevelObject {
    PixelPosition getDrawnFrom();
    Coordinates getOffset();
    Runnable getOnRemoval();
    void holdStill();
    void motionUpdate();
    void placeSprite(double alpha);
    void spawnIntoScene();

    @Override
    default double previousTop() {
        return getDrawnFrom().y();
    }
}
