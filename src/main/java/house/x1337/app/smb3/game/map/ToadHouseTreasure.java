package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.ToadHouseTreasureMode;
import house.x1337.app.smb3.enumeration.ToadHouseType;

import java.util.List;
import java.util.function.Predicate;

import static house.x1337.app.smb3.enumeration.ToadHouseTreasureMode.BY_CHEST;
import static house.x1337.app.smb3.enumeration.ToadHouseTreasureMode.BY_TYPE;
import static house.x1337.app.smb3.enumeration.ToadHouseType.POWER_UP_DRAW;
import static java.lang.Math.clamp;

/**
 * What the chests of a Toad House give: an item per chest, left to right, or every chest by the house's type. A
 * house with no choice stored gives {@link #STANDARD}, the power-up draw.
 *
 * @param chestItems one item per chest, left to right; {@code null} for an empty chest
 */
public record ToadHouseTreasure(
    ToadHouseTreasureMode mode,
    List<ItemType> chestItems,
    ToadHouseType type
) {
    public static final int CHESTS = 3;
    public static final ToadHouseTreasure STANDARD = new ToadHouseTreasure(BY_TYPE, List.of(), POWER_UP_DRAW);

    /**
     * @param chest     the chest opened, 0 for the leftmost; a chest past the third counts as the third
     * @param roll      a random number for a draw
     * @param onboarded the items that can be given
     * @return the item the chest gives, or {@code null} when it gives none
     */
    public ItemType itemFor(
        final int chest,
        final int roll,
        final Predicate<ItemType> onboarded
    ) {
        if (mode == BY_CHEST) {
            final int index = clamp(chest, 0, CHESTS - 1);
            final ItemType item = chestItems != null && index < chestItems.size() ? chestItems.get(index) : null;
            return item != null && onboarded.test(item) ? item : null;
        }
        return (type == null ? POWER_UP_DRAW : type).draw(roll, onboarded);
    }
}
