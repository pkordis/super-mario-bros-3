package house.x1337.app.smb3.game.player;

import house.x1337.app.smb3.enumeration.ItemType;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static java.lang.Math.floorMod;

/**
 * The items a player holds between levels: {@value #BANKS} banks of {@value #BANK_SIZE} slots, filled from the first
 * slot on. Moving between banks wraps around and skips the empty ones, bank 0 excepted. See kb/inventory.md.
 */
public final class Inventory {
    public static final int BANK_SIZE = 7;
    public static final int BANKS = 3;
    public static final int SLOTS = BANK_SIZE * BANKS;

    private final ItemType[] slots = new ItemType[SLOTS];

    /** @return the slot the next item goes to: the first empty one, or the last when every slot is taken */
    public int nextSlot() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (slots[slot] == null) {
                return slot;
            }
        }
        return SLOTS - 1;
    }

    /** Puts {@code item} in {@link #nextSlot()}, over the last item when the inventory is full. */
    public int add(final ItemType item) {
        final int slot = nextSlot();
        slots[slot] = item;
        return slot;
    }

    public ItemType get(final int slot) {
        return slots[slot];
    }

    /** Takes the item out of {@code slot}; every item after it moves one slot back, so no gap is left. */
    public void remove(final int slot) {
        System.arraycopy(slots, slot + 1, slots, slot, SLOTS - slot - 1);
        slots[SLOTS - 1] = null;
    }

    public List<ItemType> bank(final int bank) {
        return Arrays.asList(Arrays.copyOfRange(slots, bank * BANK_SIZE, (bank + 1) * BANK_SIZE));
    }

    public int bankOf(final int slot) {
        return slot / BANK_SIZE;
    }

    public boolean isBankEmpty(final int bank) {
        return bank(bank).stream().allMatch(Objects::isNull);
    }

    /**
     * @param step 1 for the next bank, -1 for the previous one
     * @return the bank reached from {@code bank}, wrapping around and passing over empty banks other than bank 0
     */
    public int nextBank(final int bank, final int step) {
        int next = bank;
        do {
            next = floorMod(next + step, BANKS);
        } while (next != 0 && isBankEmpty(next));
        return next;
    }

    public void clear() {
        Arrays.fill(slots, null);
    }
}
