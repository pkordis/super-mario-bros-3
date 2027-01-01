package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.BakedLayerPainter;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.service.LevelObjectData;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.TREASURE_BOX;

/**
 * Where a Hammer Bro battle's treasure box drops in once no brother is left, and the item it gives
 * ({@value #REWARD} in its data). It is only a mark: the game never draws it and nothing touches it.
 */
@Getter
@Prototype
@RequiredArgsConstructor
public final class TreasureBoxMarker implements LevelObject, BakedLayerPainter {
    public static final String REWARD = "reward";

    private final LevelObjectType type = TREASURE_BOX;
    private final GameEngine gameEngine;
    private final ImageResource imageResource;
    private final Coordinates offset;
    private ItemType reward;

    @Override
    public void configure(final LevelObjectData data) {
        reward = data.getEnum(ItemType.class, REWARD).orElse(null);
    }

    public Optional<ItemType> findReward() {
        return Optional.ofNullable(reward);
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public boolean isPassableForPlayers() {
        return true;
    }

    @Override
    public boolean isShownInTheGame() {
        return false;
    }
}
