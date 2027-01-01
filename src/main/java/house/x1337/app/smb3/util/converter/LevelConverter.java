package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.ToadHouseTreasureMode;
import house.x1337.app.smb3.enumeration.ToadHouseType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.model.repository.LevelRecord;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.game.map.Level.DEFAULT_TIME;

/**
 * Turns Levels into their records and back. A record stored before Levels had a time reads as
 * {@link Level#DEFAULT_TIME}, one without a type as {@link LevelType#DEFAULT}, and one without brother Levels as none;
 * an empty chest is stored as an empty name, and a name that is no longer an item or a type reads as none.
 */
public interface LevelConverter {
    default Level toLevel(final LevelRecord record) {
        return Level.builder()
            .id(record.getId())
            .worldMapId(record.getWorldMapId())
            .anchor(record.getAnchor())
            .cell(record.getCell())
            .number(record.getNumber())
            .levelSceneId(record.getLevelSceneId())
            .time(record.getTime() == null ? DEFAULT_TIME : record.getTime())
            .toadHouseTreasure(toTreasure(record))
            .lockCell(record.getLockCell())
            .type(record.getType() == null ? LevelType.DEFAULT : record.getType())
            .description(record.getDescription())
            .brotherLevelIds(record.getBrotherLevelIds() == null ? List.of() : List.copyOf(record.getBrotherLevelIds()))
            .build();
    }

    default LevelRecord toLevelRecord(final Level level) {
        final ToadHouseTreasure treasure = level.getToadHouseTreasure();
        return LevelRecord.builder()
            .id(level.getId())
            .worldMapId(level.getWorldMapId())
            .anchor(level.getAnchor())
            .cell(level.getCell())
            .number(level.getNumber())
            .levelSceneId(level.getLevelSceneId())
            .time(level.getTime())
            .toadHouseTreasureMode(treasure == null || treasure.mode() == null ? null : treasure.mode().name())
            .toadHouseChestItems(treasure == null || treasure.chestItems() == null ? null : treasure.chestItems()
                .stream()
                .map(item -> item == null ? "" : item.name())
                .toList())
            .toadHouseType(treasure == null || treasure.type() == null ? null : treasure.type().name())
            .lockCell(level.getLockCell())
            .type(level.getType())
            .description(level.getDescription())
            .brotherLevelIds(level.getBrotherLevelIds() == null ? List.of() : List.copyOf(level.getBrotherLevelIds()))
            .build();
    }

    private ToadHouseTreasure toTreasure(final LevelRecord record) {
        final Optional<ToadHouseTreasureMode> mode = findConstant(
            ToadHouseTreasureMode.values(), record.getToadHouseTreasureMode());
        if (mode.isEmpty()) {
            return null;
        }
        final List<ItemType> chestItems = new ArrayList<>();
        if (record.getToadHouseChestItems() != null) {
            record.getToadHouseChestItems()
                .forEach(name -> chestItems.add(findConstant(ItemType.values(), name).orElse(null)));
        }
        return new ToadHouseTreasure(
            mode.get(),
            chestItems,
            findConstant(ToadHouseType.values(), record.getToadHouseType()).orElse(null)
        );
    }

    private <E extends Enum<E>> Optional<E> findConstant(
        final E[] constants,
        final String name
    ) {
        return Arrays.stream(constants).filter(constant -> constant.name().equals(name)).findFirst();
    }
}
