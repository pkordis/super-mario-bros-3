package house.x1337.app.smb3.game.hud;

import house.x1337.app.smb3.game.player.Inventory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.game.hud.InventoryPanel.FLIP_FRAMES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class InventoryAwardTest {
    private final Inventory inventory = new Inventory();
    private final InventoryPanel panel = new InventoryPanel();
    private final List<Integer> plannedColumns = new ArrayList<>();

    @Test
    @DisplayName("The panel opens on the slot's bank, and the item flies only once it is open")
    void theItemWaitsForTheOpenPanel() {
        // Prepare
        for (int slot = 0; slot < Inventory.BANK_SIZE + 1; slot++) {
            inventory.add(FIRE_FLOWER);
        }
        final InventoryAward award = new InventoryAward(SUPER_LEAF, inventory.nextSlot(), inventory, panel);
        award.begin();
        boolean flyingBeforeTheInventoryOpened = false;

        // Execute
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
            award.tick(this::plan);
            if (frame < FLIP_FRAMES - 1 && award.findFlight().isPresent()) {
                flyingBeforeTheInventoryOpened = true;
            }
        }

        // Verify
        assertThat(panel.getBank()).isEqualTo(1);
        assertThat(flyingBeforeTheInventoryOpened).isFalse();
        assertThat(award.findFlight()).isPresent();
        assertThat(plannedColumns).containsExactly(1);
    }

    @Test
    @DisplayName("On landing the item goes into its slot, which blinks, and the award is done")
    void theItemLandsInItsSlot() {
        // Prepare
        final InventoryAward award = new InventoryAward(SUPER_LEAF, 0, inventory, panel);
        award.begin();

        // Execute
        for (int frame = 0; frame < FLIP_FRAMES + 100; frame++) {
            panel.tick();
            award.tick(this::plan);
        }

        // Verify
        assertThat(award.isLanded()).isTrue();
        assertThat(award.findFlight()).isEmpty();
        assertThat(inventory.get(0)).isEqualTo(SUPER_LEAF);
        assertThat(inventory.get(1)).as("Added once").isNull();
        assertThat(panel.getFlashingSlot()).isZero();
    }

    @Test
    @DisplayName("A flight planned for a column lands on that column's slot of the bar")
    void thePlannerAimsAtTheSlot() {
        // Prepare
        final InventoryItemFlightPlanner planner = new InventoryItemFlightPlanner();

        // Execute
        final InventoryItemFlight flight = planner.toColumn(
            InventoryItemFlightPlanner.PLAYFIELD_CENTRE_X,
            InventoryItemFlightPlanner.PLAYFIELD_CENTRE_Y,
            2
        );

        // Verify
        assertThat(InventoryItemFlightPlanner.PLAYFIELD_CENTRE_X).isCloseTo(120, within(1e-9));
        assertThat(InventoryItemFlightPlanner.PLAYFIELD_CENTRE_Y).isCloseTo(88, within(1e-9));
        assertThat(flight.getX()).isCloseTo(120, within(1e-9));
        assertThat(flight.getY()).isCloseTo(88, within(1e-9));
        assertThat(flight.getLandingX()).as("Slot 3's 112 HUD pixels, scaled to the window")
            .isCloseTo(112 * 256 / 240.0, within(1e-9));
        assertThat(flight.getLandingY()).isCloseTo(208, within(1e-9));
    }

    private InventoryItemFlight plan(final int column) {
        plannedColumns.add(column);
        return new InventoryItemFlight(120, 88, 64 + column * 24, 208);
    }
}
