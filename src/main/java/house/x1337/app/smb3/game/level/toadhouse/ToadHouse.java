package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.game.hud.InventoryAward;
import house.x1337.app.smb3.game.hud.InventoryItemFlight;
import house.x1337.app.smb3.game.hud.InventoryPanel;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.game.player.Inventory;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * The chests of a Toad House and the award of the one opened: only one chest opens per visit. Opening it halts the
 * game, flips the inventory open on the bank its item goes to, and once the inventory is open the item flies there,
 * lands in its slot and blinks. The visit is over {@value #VISIT_END_FRAMES} frames after the chest opened. See
 * kb/toad-house.md.
 */
@Getter
@RequiredArgsConstructor
public final class ToadHouse {
    public static final int VISIT_END_FRAMES = 255;

    private final List<ToadHouseChest> chests;
    private final ToadHouseTreasure treasure;
    private final Predicate<ItemType> onboarded;
    private final IntSupplier roll;
    private final Inventory inventory;
    private final InventoryPanel panel;

    private ToadHouseChest openedChest;
    private ItemType award;
    private int awardSlot = -1;
    private InventoryAward inventoryAward;
    private int framesSinceOpening;

    public boolean isOpened() {
        return openedChest != null;
    }

    public boolean isOver() {
        return isOpened() && framesSinceOpening >= VISIT_END_FRAMES;
    }

    /**
     * Opens the chest the player stands in front of, unless one is open already.
     *
     * @param x a point of the player, in level pixels
     * @param y a point of the player, in level pixels
     * @return the chest opened
     */
    public Optional<ToadHouseChest> open(
        final double x,
        final double y
    ) {
        if (isOpened()) {
            return Optional.empty();
        }
        final Optional<ToadHouseChest> chest = chests.stream().filter(candidate -> candidate.contains(x, y)).findFirst();
        chest.ifPresent(opened -> {
            openedChest = opened;
            award = treasure.itemFor(opened.number(), roll.getAsInt(), onboarded);
            awardSlot = inventory.nextSlot();
            if (award != null) {
                inventoryAward = new InventoryAward(award, awardSlot, inventory, panel);
            }
            panel.openOn(inventory.bankOf(awardSlot));
        });
        return chest;
    }

    public void tick(final BiFunction<ToadHouseChest, Integer, InventoryItemFlight> planner) {
        if (!isOpened()) {
            return;
        }
        framesSinceOpening++;
        if (inventoryAward != null) {
            inventoryAward.tick(column -> planner.apply(openedChest, column));
        }
    }

    public Optional<InventoryAward> findInventoryAward() {
        return Optional.ofNullable(inventoryAward);
    }

    public Optional<InventoryItemFlight> findFlight() {
        return findInventoryAward().flatMap(InventoryAward::findFlight);
    }
}
