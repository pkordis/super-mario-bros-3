package house.x1337.app.smb3.game.object.level.cable;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.service.LevelObjectData;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.CABLE_COG;
import static house.x1337.app.smb3.model.game.ColorVariant.DEFAULT;

/**
 * A turning cog at the end of a cable. Nothing collides with it; a cable-bound wooden platform reaching it turns back
 * ({@link CableCogAnimator} turns it). A cog whose data sets {@value #AUTO} to {@code true} starts the platform on its
 * cable without waiting for a player to stand on it.
 */
@Getter
@Prototype
@RequiredArgsConstructor
public final class CableCogLevelObject implements AnimatableLevelObject {
    static final String AUTO = "auto";

    private final LevelObjectType type = CABLE_COG;
    private final GameEngine gameEngine;
    private final ImageResource imageResource;
    private final Coordinates offset;
    private ColorVariant colorVariant = DEFAULT;
    private boolean autoStart;

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public boolean isPassableForPlayers() {
        return true;
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        autoStart = data.getBoolean(AUTO);
    }
}
