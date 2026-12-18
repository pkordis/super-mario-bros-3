package house.x1337.app.smb3.game.hud;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.InventoryItemLook;
import house.x1337.app.smb3.game.player.Inventory;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.enumeration.InventoryItemLook.FULL;
import static house.x1337.app.smb3.enumeration.InventoryItemLook.SILHOUETTE;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.BLANK;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.BOTTOM_BAR;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.NEW_ROW;
import static house.x1337.app.smb3.game.hud.InventoryPanel.RowContent.TOP_BAR;

/**
 * Whether the status bar shows the inventory, which bank, and the flip between the two. A flip lasts
 * {@value #FLIP_FRAMES} frames: the bar's rows blank out one a frame, the colour changes, and the other picture is
 * drawn in, its frame first squeezed in the middle and then opened out. See kb/inventory.md, "The flip".
 *
 * <p>An inventory opened from the map has a selected item, the only one drawn in full colour once the panel is fully
 * open; every other item is drawn as its silhouette. A slot the panel flashes alternates between the two. See
 * kb/inventory.md, "Selecting and flashing".
 *
 * <p>{@link #getRevision()} goes up on every change of what the bar shows, so the status bar repaints only then.
 */
@Getter
@Prototype
public final class InventoryPanel {
    public static final int FLIP_FRAMES = 13;
    public static final int FIRST_BAR_ROW = 1;
    public static final int LAST_BAR_ROW = 4;
    static final int BLANKING_FRAMES = 4;
    static final int COLOUR_FRAMES = 1;
    static final int FLASH_MASK = 24;
    private static final List<Integer> BLANKING_ORDER = List.of(1, 4, 2, 3);
    private static final List<RowStep> DRAWING_STEPS = List.of(
        new RowStep(2, TOP_BAR),
        new RowStep(3, BOTTOM_BAR),
        new RowStep(2, BLANK),
        new RowStep(3, BLANK),
        new RowStep(2, NEW_ROW),
        new RowStep(3, NEW_ROW),
        new RowStep(1, NEW_ROW),
        new RowStep(4, NEW_ROW)
    );

    private boolean open;
    private int framesFlipped = FLIP_FRAMES;
    private int bank;
    private int flashingSlot = -1;
    private boolean selecting;
    private int selectedColumn;
    private int ticks;
    private int revision;

    /** What one of the bar's rows shows during a flip. */
    public enum RowContent {
        BLANK,
        BOTTOM_BAR,
        NEW_ROW,
        OLD_ROW,
        TOP_BAR
    }

    private record RowStep(int row, RowContent content) {
    }

    public boolean isFlipping() {
        return framesFlipped < FLIP_FRAMES;
    }

    public boolean isFullyOpen() {
        return open && !isFlipping();
    }

    /** @return whether the inventory is on the bar, in full or as the picture a flip goes to or comes from */
    public boolean isShowing() {
        return open || isFlipping();
    }

    /** Flips the bar over to the other picture; the inventory opens on bank 0. Ignored while a flip runs. */
    public boolean toggle() {
        if (isFlipping()) {
            return false;
        }
        if (open) {
            startFlip(false, bank);
        } else {
            startFlip(true, 0);
            selecting = true;
            selectedColumn = 0;
        }
        return true;
    }

    /** Flips the inventory open on {@code bank}, at once if the bar is closed, with no item selected. */
    public void openOn(final int bank) {
        startFlip(true, bank);
        selecting = false;
    }

    /** @return whether the bank changed: only while the inventory is fully open */
    public boolean changeBank(
        final int step,
        final Inventory inventory
    ) {
        if (!isFullyOpen()) {
            return false;
        }
        bank = inventory.nextBank(bank, step);
        selectedColumn = 0;
        revision++;
        return true;
    }

    /**
     * Moves the selection {@code step} columns along the bank, wrapping at its ends and passing over empty slots. Only
     * while an inventory opened from the map is fully open, and only when the inventory's first slot holds an item.
     *
     * @return whether the selection moved
     */
    public boolean moveSelection(
        final int step,
        final Inventory inventory
    ) {
        if (!selecting || !isFullyOpen() || inventory.get(0) == null) {
            return false;
        }
        for (int tried = 0; tried < Inventory.BANK_SIZE; tried++) {
            selectedColumn = Math.floorMod(selectedColumn + step, Inventory.BANK_SIZE);
            if (inventory.get(selectedSlot()) != null) {
                break;
            }
        }
        revision++;
        return true;
    }

    /** @return the selected slot, or -1 when the inventory has no selection */
    public int getSelectedSlot() {
        return selecting ? selectedSlot() : -1;
    }

    /**
     * Follows the selected item being used and taken out of {@code inventory}: a bank left with an empty first slot
     * gives way to the bank before it, the first column is selected again, and it blinks until the panel closes.
     */
    public void showItemUsed(final Inventory inventory) {
        while (bank > 0 && inventory.get(bank * Inventory.BANK_SIZE) == null) {
            bank--;
        }
        selectedColumn = 0;
        flash(selectedSlot());
    }

    /** Flips an inventory that is fully open shut, the same as {@link #toggle()} does. */
    public boolean close() {
        return isFullyOpen() && toggle();
    }

    /** The item in {@code slot} blinks from now on, until the panel flips shut or is reset. */
    public void flash(final int slot) {
        flashingSlot = slot;
        revision++;
    }

    /** @return how the item in {@code slot} is drawn on this frame */
    public InventoryItemLook lookOf(final int slot) {
        if (slot == flashingSlot) {
            return (ticks & FLASH_MASK) != 0 ? FULL : SILHOUETTE;
        }
        return selecting && isFullyOpen() && slot == selectedSlot() ? FULL : SILHOUETTE;
    }

    public void tick() {
        final InventoryItemLook flashLook = lookOf(flashingSlot);
        ticks++;
        if (isFlipping()) {
            framesFlipped++;
            revision++;
        }
        if (flashingSlot >= 0 && flashLook != lookOf(flashingSlot)) {
            revision++;
        }
    }

    public void reset() {
        open = false;
        framesFlipped = FLIP_FRAMES;
        bank = 0;
        flashingSlot = -1;
        selecting = false;
        selectedColumn = 0;
        revision++;
    }

    /**
     * @param row one of the bar's rows, {@value #FIRST_BAR_ROW} to {@value #LAST_BAR_ROW} from the top; the rows above
     *            and below never change
     * @return what the row shows: the picture flipped from ({@link RowContent#OLD_ROW}), the one flipped to
     *         ({@link RowContent#NEW_ROW}), blank, or the new picture's top or bottom bar
     */
    public RowContent rowContent(final int row) {
        if (!isFlipping()) {
            return NEW_ROW;
        }
        if (framesFlipped <= BLANKING_FRAMES) {
            return BLANKING_ORDER.subList(0, framesFlipped).contains(row) ? BLANK : RowContent.OLD_ROW;
        }
        RowContent content = BLANK;
        final int steps = framesFlipped - BLANKING_FRAMES - COLOUR_FRAMES;
        for (final RowStep step : DRAWING_STEPS.subList(0, Math.clamp(steps, 0, DRAWING_STEPS.size()))) {
            if (step.row() == row) {
                content = step.content();
            }
        }
        return content;
    }

    private int selectedSlot() {
        return bank * Inventory.BANK_SIZE + selectedColumn;
    }

    private void startFlip(
        final boolean opening,
        final int bank
    ) {
        open = opening;
        this.bank = bank;
        framesFlipped = 0;
        if (!opening) {
            flashingSlot = -1;
        }
        revision++;
    }
}
