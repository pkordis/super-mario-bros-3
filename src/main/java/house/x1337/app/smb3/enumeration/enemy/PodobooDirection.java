package house.x1337.app.smb3.enumeration.enemy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How a Podoboo travels, set by its {@value #DIRECTION_ATTRIBUTE} data: up out of the lava and back, or down from the
 * ceiling and back. One that leaps out of the lava starts {@code shiftX} pixels right of its cell.
 */
@Getter
@RequiredArgsConstructor
public enum PodobooDirection {
    HIGH_TO_LOW(0),
    LOW_TO_HIGH(8);

    public static final String DIRECTION_ATTRIBUTE = "direction";

    private final int shiftX;
}