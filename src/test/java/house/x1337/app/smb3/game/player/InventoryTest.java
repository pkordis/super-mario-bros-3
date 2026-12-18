package house.x1337.app.smb3.game.player;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.game.player.Inventory.BANK_SIZE;
import static house.x1337.app.smb3.game.player.Inventory.SLOTS;
import static org.assertj.core.api.Assertions.assertThat;

class InventoryTest {
    private final Inventory inventory = new Inventory();

    @Test
    @DisplayName("Three banks of seven slots, filled from the first slot on")
    void itemsFillTheFirstEmptySlot() {
        // Prepare
        inventory.add(SUPER_MUSHROOM);

        // Execute
        final int slot = inventory.add(FIRE_FLOWER);

        // Verify
        assertThat(SLOTS).isEqualTo(21);
        assertThat(slot).isEqualTo(1);
        assertThat(inventory.bank(0)).startsWith(SUPER_MUSHROOM, FIRE_FLOWER).hasSize(BANK_SIZE);
        assertThat(inventory.nextSlot()).isEqualTo(2);
    }

    @Test
    @DisplayName("A full inventory takes a new item over its last item")
    void aFullInventoryOverwritesTheLastSlot() {
        // Prepare
        for (int slot = 0; slot < SLOTS; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }

        // Execute
        final int slot = inventory.add(FIRE_FLOWER);

        // Verify
        assertThat(slot).isEqualTo(SLOTS - 1);
        assertThat(inventory.get(SLOTS - 1)).isEqualTo(FIRE_FLOWER);
        assertThat(inventory.get(SLOTS - 2)).isEqualTo(SUPER_MUSHROOM);
        assertThat(inventory.bankOf(slot)).isEqualTo(2);
    }

    @Test
    @DisplayName("With items in the first two banks, down from bank 2 goes to bank 1 and up from bank 1 to bank 2")
    void bankChangesWrapAroundAndSkipEmptyBanks() {
        // Prepare
        for (int slot = 0; slot < BANK_SIZE + 1; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }

        // Execute & Verify
        assertThat(inventory.nextBank(0, 1)).isEqualTo(1);
        assertThat(inventory.nextBank(1, 1)).as("The empty third bank is skipped").isEqualTo(0);
        assertThat(inventory.nextBank(0, -1)).as("Up from the first wraps to the last with items").isEqualTo(1);
        assertThat(inventory.nextBank(1, -1)).isEqualTo(0);
    }

    @Test
    @DisplayName("An empty inventory always stays on bank 1")
    void anEmptyInventoryStaysOnTheFirstBank() {
        // Execute & Verify
        assertThat(inventory.nextBank(0, 1)).isZero();
        assertThat(inventory.nextBank(0, -1)).isZero();
        assertThat(inventory.isBankEmpty(0)).isTrue();
    }

    @Test
    @DisplayName("Taking an item out moves every item after it one slot back, across banks")
    void removingAnItemShiftsTheRestOver() {
        // Prepare
        for (int slot = 0; slot < BANK_SIZE; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        inventory.add(FIRE_FLOWER);

        // Execute
        inventory.remove(2);

        // Verify
        assertThat(inventory.get(BANK_SIZE - 1)).as("The second bank's first item moved into the first bank")
            .isEqualTo(FIRE_FLOWER);
        assertThat(inventory.get(BANK_SIZE)).isNull();
        assertThat(inventory.nextSlot()).isEqualTo(BANK_SIZE);
    }

    @Test
    @DisplayName("Taking the last slot's item out of a full inventory leaves the last slot empty")
    void removingTheLastSlotEmptiesIt() {
        // Prepare
        for (int slot = 0; slot < SLOTS; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }

        // Execute
        inventory.remove(SLOTS - 1);

        // Verify
        assertThat(inventory.get(SLOTS - 1)).isNull();
        assertThat(inventory.get(SLOTS - 2)).isEqualTo(SUPER_MUSHROOM);
    }
}