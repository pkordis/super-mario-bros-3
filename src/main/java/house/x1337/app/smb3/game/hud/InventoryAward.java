package house.x1337.app.smb3.game.hud;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.game.player.Inventory;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.function.IntFunction;

/**
 * An item handed to the player through the inventory: the panel flips open on the bank of the item's slot, then the
 * item flies to the slot, goes into the inventory as it lands, and blinks there. See kb/inventory.md, "Awards".
 */
@Getter
@RequiredArgsConstructor
public final class InventoryAward {
    private final ItemType item;
    private final int slot;
    private final Inventory inventory;
    private final InventoryPanel panel;
    private InventoryItemFlight flight;
    private boolean landed;

    public void begin() {
        panel.openOn(inventory.bankOf(slot));
    }

    /** @param planner the flight to the slot of the given column of the bar, asked for once the panel is open */
    public void tick(final IntFunction<InventoryItemFlight> planner) {
        if (landed) {
            return;
        }
        if (flight == null && panel.isFullyOpen()) {
            flight = planner.apply(slot % Inventory.BANK_SIZE);
        }
        if (flight != null && flight.step()) {
            panel.flash(inventory.add(item));
            flight = null;
            landed = true;
        }
    }

    public Optional<InventoryItemFlight> findFlight() {
        return Optional.ofNullable(flight);
    }
}
