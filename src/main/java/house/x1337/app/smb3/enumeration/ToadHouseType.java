package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * What every chest of a Toad House gives: one item, or a draw among three. A draw reads one of
 * {@value #DRAW_ENTRIES} entries that name the first, second and third item in turn, so the first wins 6 times in
 * 16 and the others 5 times each. See kb/toad-house.md, "What a chest gives".
 */
@Getter
@GameEnum
public enum ToadHouseType {
    FROG_SUIT_HOUSE,
    HAMMER_SUIT_HOUSE,
    POWER_UP_DRAW,
    POWER_WING_HOUSE,
    SUIT_DRAW,
    TANOOKI_SUIT_HOUSE,
    WARP_WHISTLE_HOUSE;

    static final int DRAW_ENTRIES = 16;

    private String label;
    private List<ItemType> items;

    /** @return whether any of its items can be given, so the house can be chosen */
    public boolean isAvailable(final Predicate<ItemType> onboarded) {
        return items.stream().anyMatch(onboarded);
    }

    /**
     * @param roll      any non-negative number; only its lowest four bits count
     * @param onboarded the items that can be given; the draw keeps to them
     * @return the item a chest gives, or {@code null} when none of the house's items can be given
     */
    public ItemType draw(final int roll, final Predicate<ItemType> onboarded) {
        final List<ItemType> entries = IntStream.range(0, DRAW_ENTRIES)
            .mapToObj(entry -> items.get(entry % items.size()))
            .filter(onboarded)
            .toList();
        if (entries.isEmpty()) {
            return null;
        }
        return entries.get((roll & (DRAW_ENTRIES - 1)) % entries.size());
    }
}
