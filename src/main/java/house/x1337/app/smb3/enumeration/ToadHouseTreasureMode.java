package house.x1337.app.smb3.enumeration;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** How a Toad House's chests are filled: one item chosen for each chest, or the same rule for all, by house type. */
@Getter
@RequiredArgsConstructor
public enum ToadHouseTreasureMode {
    BY_CHEST("Item per chest"),
    BY_TYPE("By Toad House type");

    private final String label;

    @Override
    public String toString() {
        return label;
    }
}
