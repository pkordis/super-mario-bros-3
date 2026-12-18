package house.x1337.app.smb3.game.hud;

import house.x1337.app.smb3.enumeration.InventoryItemLook;
import house.x1337.app.smb3.game.hud.InventoryPanel.RowContent;
import house.x1337.app.smb3.game.player.Inventory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.InventoryItemLook.FULL;
import static house.x1337.app.smb3.enumeration.InventoryItemLook.SILHOUETTE;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.game.hud.InventoryPanel.FLIP_FRAMES;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.BLANK;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.BOTTOM_BAR;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.NEW_ROW;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.OLD_ROW;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.TOP_BAR;
import static org.assertj.core.api.Assertions.assertThat;

class InventoryPanelTest {
    private final InventoryPanel panel = new InventoryPanel();

    @Test
    @DisplayName("A flip lasts 13 frames: four rows blank out, the colour changes, then the new picture is drawn in")
    void theFlipFrameByFrame() {
        // Prepare
        panel.toggle();
        final List<List<RowContent>> frames = new ArrayList<>();

        // Execute
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
            frames.add(rows());
        }

        // Verify
        assertThat(FLIP_FRAMES).isEqualTo(13);
        assertThat(frames.get(0)).containsExactly(BLANK, OLD_ROW, OLD_ROW, OLD_ROW);
        assertThat(frames.get(1)).containsExactly(BLANK, OLD_ROW, OLD_ROW, BLANK);
        assertThat(frames.get(3)).containsExactly(BLANK, BLANK, BLANK, BLANK);
        assertThat(frames.get(4)).as("The colour changes").containsExactly(BLANK, BLANK, BLANK, BLANK);
        assertThat(frames.get(5)).containsExactly(BLANK, TOP_BAR, BLANK, BLANK);
        assertThat(frames.get(6)).as("The frame squeezed in the middle").containsExactly(BLANK, TOP_BAR, BOTTOM_BAR, BLANK);
        assertThat(frames.get(8)).containsExactly(BLANK, BLANK, BLANK, BLANK);
        assertThat(frames.get(10)).containsExactly(BLANK, NEW_ROW, NEW_ROW, BLANK);
        assertThat(frames.get(12)).containsExactly(NEW_ROW, NEW_ROW, NEW_ROW, NEW_ROW);
        assertThat(panel.isFullyOpen()).isTrue();
    }

    @Test
    @DisplayName("The map opens the inventory on bank 1, and a second toggle flips it shut")
    void toggleOpensAndCloses() {
        // Prepare
        final Inventory inventory = new Inventory();
        for (int slot = 0; slot < Inventory.BANK_SIZE + 1; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        panel.toggle();
        flip();
        panel.changeBank(1, inventory);
        panel.toggle();
        flip();

        // Execute
        panel.toggle();

        // Verify
        assertThat(panel.isOpen()).isTrue();
        assertThat(panel.getBank()).isZero();
    }

    @Test
    @DisplayName("A toggle during a flip and a bank change before the inventory is open are ignored")
    void flipsAreNotInterrupted() {
        // Prepare
        final Inventory inventory = new Inventory();
        for (int slot = 0; slot < Inventory.BANK_SIZE + 1; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        panel.toggle();
        panel.tick();

        // Execute
        final boolean toggled = panel.toggle();
        final boolean changed = panel.changeBank(1, inventory);

        // Verify
        assertThat(toggled).isFalse();
        assertThat(changed).isFalse();
        assertThat(panel.isOpen()).isTrue();
        assertThat(panel.getBank()).isZero();
    }

    @Test
    @DisplayName("A flashing item is drawn in full colour 24 frames out of 32, and as its silhouette the rest")
    void aFlashingItemBlinks() {
        // Prepare
        panel.openOn(0);
        flip();
        panel.flash(3);
        int full = 0;

        // Execute
        for (int frame = 0; frame < 32; frame++) {
            if (panel.lookOf(3) == FULL) {
                full++;
            }
            panel.tick();
        }

        // Verify
        assertThat(full).isEqualTo(24);
        assertThat(panel.lookOf(2)).as("The Toad House selects no item").isEqualTo(SILHOUETTE);
    }

    @Test
    @DisplayName("Opened from the map, the first item is selected and drawn in full colour once the panel is open")
    void theFirstItemIsSelected() {
        // Prepare
        panel.toggle();
        final InventoryItemLook duringTheFlip = panel.lookOf(0);

        // Execute
        flip();

        // Verify
        assertThat(duringTheFlip).isEqualTo(SILHOUETTE);
        assertThat(panel.getSelectedSlot()).isZero();
        assertThat(panel.lookOf(0)).isEqualTo(FULL);
        assertThat(panel.lookOf(1)).isEqualTo(SILHOUETTE);
    }

    @Test
    @DisplayName("Right and left move the selection over the empty slots and wrap at the bank's ends")
    void theSelectionPassesOverEmptySlots() {
        // Prepare - items in slots 0 to 2, the bank's other four slots empty
        final Inventory inventory = new Inventory();
        for (int slot = 0; slot < 3; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        panel.toggle();
        flip();
        final List<Integer> slots = new ArrayList<>();

        // Execute
        for (int press = 0; press < 3; press++) {
            panel.moveSelection(1, inventory);
            slots.add(panel.getSelectedSlot());
        }
        panel.moveSelection(-1, inventory);
        slots.add(panel.getSelectedSlot());

        // Verify
        assertThat(slots).containsExactly(1, 2, 0, 2);
        assertThat(panel.lookOf(2)).isEqualTo(FULL);
        assertThat(panel.lookOf(0)).isEqualTo(SILHOUETTE);
    }

    @Test
    @DisplayName("The selection stays put with an empty first slot, before the panel is open, and in the Toad House")
    void theSelectionMovesOnlyWhenItCan() {
        // Prepare
        final Inventory empty = new Inventory();
        final Inventory full = new Inventory();
        full.add(SUPER_MUSHROOM);
        full.add(SUPER_MUSHROOM);
        panel.toggle();
        final boolean whileFlipping = panel.moveSelection(1, full);
        flip();
        final boolean withAnEmptyFirstSlot = panel.moveSelection(1, empty);
        final InventoryPanel toadHouse = new InventoryPanel();
        toadHouse.openOn(0);
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            toadHouse.tick();
        }

        // Execute
        final boolean inTheToadHouse = toadHouse.moveSelection(1, full);

        // Verify
        assertThat(whileFlipping).isFalse();
        assertThat(withAnEmptyFirstSlot).isFalse();
        assertThat(inTheToadHouse).isFalse();
        assertThat(toadHouse.getSelectedSlot()).isEqualTo(-1);
    }

    @Test
    @DisplayName("A bank change selects the bank's first item")
    void aBankChangeSelectsTheFirstItem() {
        // Prepare
        final Inventory inventory = new Inventory();
        for (int slot = 0; slot < Inventory.BANK_SIZE + 1; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        panel.toggle();
        flip();
        panel.moveSelection(1, inventory);

        // Execute
        panel.changeBank(1, inventory);

        // Verify
        assertThat(panel.getSelectedSlot()).isEqualTo(Inventory.BANK_SIZE);
        assertThat(panel.lookOf(Inventory.BANK_SIZE)).isEqualTo(FULL);
    }

    @Test
    @DisplayName("Using the second bank's only item goes back to the first bank, selects its first item and blinks it")
    void usingAnItemFollowsTheShiftOver() {
        // Prepare
        final Inventory inventory = new Inventory();
        for (int slot = 0; slot < Inventory.BANK_SIZE + 1; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        panel.toggle();
        flip();
        panel.changeBank(1, inventory);
        inventory.remove(Inventory.BANK_SIZE);

        // Execute
        panel.showItemUsed(inventory);

        // Verify
        assertThat(panel.getBank()).isZero();
        assertThat(panel.getSelectedSlot()).isZero();
        assertThat(panel.getFlashingSlot()).isZero();
    }

    @Test
    @DisplayName("Close flips a fully open panel shut and stops its blinking, and is ignored before it is open")
    void closeFlipsAnOpenPanelShut() {
        // Prepare
        panel.toggle();
        final boolean whileOpening = panel.close();
        flip();
        panel.flash(0);

        // Execute
        final boolean closed = panel.close();

        // Verify
        assertThat(whileOpening).isFalse();
        assertThat(closed).isTrue();
        assertThat(panel.isOpen()).isFalse();
        assertThat(panel.isFlipping()).isTrue();
        assertThat(panel.getFlashingSlot()).isEqualTo(-1);
    }

    private void flip() {
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
        }
    }

    private List<RowContent> rows() {
        final List<RowContent> rows = new ArrayList<>();
        for (int row = InventoryPanel.FIRST_BAR_ROW; row <= InventoryPanel.LAST_BAR_ROW; row++) {
            rows.add(panel.rowContent(row));
        }
        return rows;
    }
}
