package house.x1337.app.smb3.game.object.level.water;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.WATER;

/**
 * A water tile, its surface or its body: not solid, and the player and objects inside it swim and sink. See
 * kb/water.md.
 */
@Getter
@RequiredArgsConstructor
public final class WaterLevelObject implements LevelObject {
    private final LevelObjectType type = WATER;
    private final GameEngine gameEngine;
    private final Coordinates offset;

    @Override
    public boolean isCollidable() {
        return false;
    }
}
