package house.x1337.app.smb3.game.object.level.spike;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.WALL_SPIKE;

/**
 * A solid tile of spikes that hurts the player who stands on it, strikes it with the head or runs into its side.
 * Only the star keeps the player safe.
 */
@Getter
@Prototype
@RequiredArgsConstructor
public final class WallSpikeLevelObject implements LevelObject {
    private final LevelObjectType type = WALL_SPIKE;
    private final GameEngine gameEngine;
    private final ImageResource imageResource;
    private final Coordinates offset;

    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        levelScenePlayer.getHurt();
    }

    @Override
    public void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        levelScenePlayer.getHurt();
    }

    @Override
    public boolean onCollisionFromTheSide(final LevelScenePlayer levelScenePlayer) {
        levelScenePlayer.getHurt();
        return false;
    }
}
