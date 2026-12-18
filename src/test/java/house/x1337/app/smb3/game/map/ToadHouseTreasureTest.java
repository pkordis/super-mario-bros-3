package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.ItemType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.function.Predicate;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.ToadHouseTreasureMode.BY_CHEST;
import static house.x1337.app.smb3.enumeration.ToadHouseType.POWER_UP_DRAW;
import static org.assertj.core.api.Assertions.assertThat;

class ToadHouseTreasureTest {
    private static final Predicate<ItemType> ONLY_THE_MUSHROOM = item -> item == SUPER_MUSHROOM;

    @Test
    @DisplayName("Item per chest: each chest gives its own item, left to right, when it can be given")
    void eachChestGivesItsOwnItem() {
        // Prepare
        final ToadHouseTreasure treasure = new ToadHouseTreasure(
            BY_CHEST,
            Arrays.asList(null, SUPER_MUSHROOM, FIRE_FLOWER),
            POWER_UP_DRAW
        );

        // Execute & Verify
        assertThat(treasure.itemFor(0, 0, ONLY_THE_MUSHROOM)).as("An empty chest").isNull();
        assertThat(treasure.itemFor(1, 0, ONLY_THE_MUSHROOM)).isEqualTo(SUPER_MUSHROOM);
        assertThat(treasure.itemFor(2, 0, ONLY_THE_MUSHROOM)).as("Not imported yet").isNull();
        assertThat(treasure.itemFor(5, 0, item -> true)).as("Past the third chest").isEqualTo(FIRE_FLOWER);
    }

    @Test
    @DisplayName("A house with no choice stored gives the power-up draw from every chest")
    void theStandardHouseDrawsAPowerUp() {
        // Execute & Verify
        assertThat(ToadHouseTreasure.STANDARD.type()).isEqualTo(POWER_UP_DRAW);
        assertThat(ToadHouseTreasure.STANDARD.itemFor(2, 7, ONLY_THE_MUSHROOM)).isEqualTo(SUPER_MUSHROOM);
    }
}
