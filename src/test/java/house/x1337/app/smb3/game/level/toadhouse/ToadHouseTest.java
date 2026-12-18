package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.game.hud.InventoryItemFlight;
import house.x1337.app.smb3.game.hud.InventoryPanel;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.game.player.Inventory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.game.hud.InventoryPanel.FLIP_FRAMES;
import static house.x1337.app.smb3.game.level.toadhouse.ToadHouse.VISIT_END_FRAMES;
import static org.assertj.core.api.Assertions.assertThat;

/** Three chests at columns 4, 7 and 10 of row 24, as in the standard Toad House. */
class ToadHouseTest {
    private static final List<ToadHouseChest> CHESTS = List.of(
        new ToadHouseChest(0, 4, 24),
        new ToadHouseChest(1, 7, 24),
        new ToadHouseChest(2, 10, 24)
    );

    private final Inventory inventory = new Inventory();
    private final InventoryPanel panel = new InventoryPanel();
    private final List<Integer> plannedColumns = new ArrayList<>();
    private final ToadHouse toadHouse = new ToadHouse(
        CHESTS,
        ToadHouseTreasure.STANDARD,
        item -> item == SUPER_MUSHROOM,
        () -> 0,
        inventory,
        panel
    );

    @Test
    @DisplayName("Standing in front of the second chest opens it and flips the inventory open on the award's bank")
    void openingAChestFlipsTheInventoryOpen() {
        // Prepare
        for (int slot = 0; slot < Inventory.BANK_SIZE + 2; slot++) {
            inventory.add(FIRE_FLOWER);
        }

        // Execute
        final Optional<ToadHouseChest> opened = toadHouse.open(7 * 16 + 20, 24 * 16 + 24);

        // Verify
        assertThat(opened).contains(CHESTS.get(1));
        assertThat(toadHouse.getAward()).isEqualTo(SUPER_MUSHROOM);
        assertThat(toadHouse.getAwardSlot()).isEqualTo(Inventory.BANK_SIZE + 2);
        assertThat(panel.isOpen()).isTrue();
        assertThat(panel.getBank()).isEqualTo(1);
    }

    @Test
    @DisplayName("Away from the chests nothing opens, and once one is open no other does")
    void onlyOneChestOpens() {
        // Prepare
        final boolean openedAway = toadHouse.open(0, 0).isPresent();
        toadHouse.open(4 * 16, 24 * 16);

        // Execute
        final Optional<ToadHouseChest> second = toadHouse.open(10 * 16, 24 * 16);

        // Verify
        assertThat(openedAway).isFalse();
        assertThat(second).isEmpty();
        assertThat(toadHouse.getOpenedChest()).isEqualTo(CHESTS.getFirst());
    }

    @Test
    @DisplayName("The award flies once the inventory is open, lands in its slot, blinks, and the visit ends at 255")
    void theAwardFliesIntoItsSlot() {
        // Prepare
        toadHouse.open(10 * 16 + 8, 24 * 16 + 8);

        boolean flyingBeforeTheInventoryOpened = false;

        // Execute
        for (int frame = 0; frame < VISIT_END_FRAMES; frame++) {
            panel.tick();
            toadHouse.tick(this::plan);
            if (frame < FLIP_FRAMES - 1 && toadHouse.findFlight().isPresent()) {
                flyingBeforeTheInventoryOpened = true;
            }
        }

        // Verify
        assertThat(flyingBeforeTheInventoryOpened).as("Not before the inventory is open").isFalse();
        assertThat(plannedColumns).containsExactly(0);
        assertThat(inventory.get(0)).isEqualTo(SUPER_MUSHROOM);
        assertThat(panel.getFlashingSlot()).isZero();
        assertThat(toadHouse.findFlight()).isEmpty();
        assertThat(toadHouse.isOver()).isTrue();
    }

    @Test
    @DisplayName("The visit does not end before a chest is opened")
    void theVisitEndsOnlyAfterAChestOpens() {
        // Execute
        for (int frame = 0; frame < VISIT_END_FRAMES * 2; frame++) {
            toadHouse.tick(this::plan);
        }

        // Verify
        assertThat(toadHouse.isOpened()).isFalse();
        assertThat(toadHouse.isOver()).isFalse();
    }

    private InventoryItemFlight plan(final ToadHouseChest chest, final int column) {
        plannedColumns.add(column);
        return new InventoryItemFlight(chest.left(), 144, 64 + column * 24, 208);
    }
}
