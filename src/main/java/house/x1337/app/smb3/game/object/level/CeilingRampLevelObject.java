package house.x1337.app.smb3.game.object.level;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SOLID_OBJECT;

/**
 * A solid tile whose underside slopes. See kb/slopes.md, "Ceiling ramps".
 */
@Getter
@RequiredArgsConstructor
public final class CeilingRampLevelObject implements LevelObject {
    private final LevelObjectType type = SOLID_OBJECT;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private final RampProfile rampProfile;

    @Override
    public Optional<RampProfile> findCeilingSlopeProfile() {
        return Optional.of(rampProfile);
    }
}
