package house.x1337.app.smb3.game.object.level.lava;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.LAVA;

/**
 * A lava tile: not solid, so the player sinks into it, and deadly to the player touching it, whatever the suit. The
 * surface, a lava tile with no lava above it, bubbles ({@link LavaAnimator}); the lava below it is still.
 */
@Getter
@RequiredArgsConstructor
public final class LavaLevelObject implements AnimatableLevelObject {
    private final LevelObjectType type = LAVA;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private final boolean surface;

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        levelScenePlayer.dieInLava();
    }
}
