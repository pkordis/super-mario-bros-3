package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.model.repository.LevelRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.ToadHouseTreasureMode.BY_CHEST;
import static house.x1337.app.smb3.enumeration.ToadHouseType.SUIT_DRAW;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

class LevelConverterTest {
    private final LevelConverter converter = new LevelConverter() {
    };

    @Test
    @DisplayName("A Level keeps its time and its Toad House chests through its record")
    void timeAndChestsRoundTrip() {
        // Prepare
        final Level level = Level.builder()
            .id("level-1")
            .worldMapId("map-1")
            .anchor(TILE)
            .cell(of(3, 4))
            .levelSceneId("scene-1")
            .time(0)
            .toadHouseTreasure(new ToadHouseTreasure(BY_CHEST, Arrays.asList(SUPER_MUSHROOM, null, null), SUIT_DRAW))
            .build();

        // Execute
        final LevelRecord record = converter.toLevelRecord(level);
        final Level back = converter.toLevel(record);

        // Verify
        assertThat(record.getToadHouseChestItems()).containsExactly("SUPER_MUSHROOM", "", "");
        assertThat(back).isEqualTo(level);
    }

    @Test
    @DisplayName("A record stored before Levels had a time reads as 300, with no chests")
    void anOldRecordReadsAsTheDefaultTime() {
        // Prepare
        final LevelRecord record = LevelRecord.builder().id("old").anchor(TILE).cell(of(1, 1)).build();

        // Execute
        final Level level = converter.toLevel(record);

        // Verify
        assertThat(level.getTime()).isEqualTo(300);
        assertThat(level.getToadHouseTreasure()).isNull();
    }

    @Test
    @DisplayName("An item or a house type that no longer exists reads as none")
    void unknownNamesReadAsNone() {
        // Prepare
        final LevelRecord record = LevelRecord.builder()
            .id("renamed")
            .toadHouseTreasureMode("BY_CHEST")
            .toadHouseChestItems(List.of("GOLDEN_MUSHROOM"))
            .toadHouseType("GONE")
            .build();

        // Execute
        final ToadHouseTreasure treasure = converter.toLevel(record).getToadHouseTreasure();

        // Verify
        assertThat(treasure.mode()).isEqualTo(BY_CHEST);
        assertThat(treasure.chestItems()).hasSize(1).containsOnlyNulls();
        assertThat(treasure.type()).isNull();
    }
}
