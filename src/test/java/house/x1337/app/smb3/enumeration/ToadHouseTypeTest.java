package house.x1337.app.smb3.enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.ItemType.WARP_WHISTLE;
import static house.x1337.app.smb3.enumeration.ToadHouseType.POWER_UP_DRAW;
import static house.x1337.app.smb3.enumeration.ToadHouseType.WARP_WHISTLE_HOUSE;
import static org.assertj.core.api.Assertions.assertThat;

class ToadHouseTypeTest {
    private static final Predicate<ItemType> EVERY_ITEM = item -> true;

    @Test
    @DisplayName("A draw over the sixteen rolls gives the first item 6 times and the others 5 times each")
    void theDrawFavoursTheFirstItem() {
        // Prepare
        final Map<ItemType, Integer> wins = new EnumMap<>(ItemType.class);

        // Execute
        for (int roll = 0; roll < 16; roll++) {
            wins.merge(POWER_UP_DRAW.draw(roll, EVERY_ITEM), 1, Integer::sum);
        }

        // Verify
        assertThat(wins).containsEntry(SUPER_MUSHROOM, 6).containsEntry(FIRE_FLOWER, 5).containsEntry(SUPER_LEAF, 5);
    }

    @Test
    @DisplayName("Only the lowest four bits of a roll count")
    void onlyTheLowestFourBitsCount() {
        // Execute & Verify
        assertThat(POWER_UP_DRAW.draw(16 + 1, EVERY_ITEM)).isEqualTo(POWER_UP_DRAW.draw(1, EVERY_ITEM));
    }

    @Test
    @DisplayName("A draw keeps to the items that can be given, and gives nothing when none can")
    void theDrawKeepsToOnboardedItems() {
        // Prepare
        final Predicate<ItemType> onlyTheMushroom = item -> item == SUPER_MUSHROOM;

        // Execute & Verify
        for (int roll = 0; roll < 16; roll++) {
            assertThat(POWER_UP_DRAW.draw(roll, onlyTheMushroom)).isEqualTo(SUPER_MUSHROOM);
        }
        assertThat(WARP_WHISTLE_HOUSE.draw(0, onlyTheMushroom)).isNull();
        assertThat(WARP_WHISTLE_HOUSE.isAvailable(onlyTheMushroom)).isFalse();
        assertThat(POWER_UP_DRAW.isAvailable(onlyTheMushroom)).isTrue();
        assertThat(WARP_WHISTLE_HOUSE.draw(9, EVERY_ITEM)).isEqualTo(WARP_WHISTLE);
    }
}
