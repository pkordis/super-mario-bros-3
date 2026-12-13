package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.util.EnumValuesMatcher;
import lombok.Getter;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * How a level scene's camera moves. {@code cruiseSpeed} is in sixteenths of a pixel per tick, and only the
 * horizontal auto-scrolls have one. {@code order} is the position in the editor's choice. See {@code kb/camera.md},
 * "Scroll modes".
 */
@Getter
@GameEnum
public enum ScrollMode implements EnumValuesMatcher<ScrollMode> {
    PLAYER_DRIVEN,
    XY_TO_TIME_FUNCTION,
    X_AXIS_AUTO_FAST,
    X_AXIS_AUTO_NORMAL,
    X_AXIS_AUTO_SLOW;

    private String label;
    private int order;
    private int cruiseSpeed;

    public boolean isAutomatic() {
        return this != PLAYER_DRIVEN;
    }

    public boolean isHorizontalAuto() {
        return isAnyOf(X_AXIS_AUTO_FAST, X_AXIS_AUTO_NORMAL, X_AXIS_AUTO_SLOW);
    }

    /** @return every mode, in the order the editor offers them */
    public List<ScrollMode> inEditorOrder() {
        return Arrays.stream(values())
            .sorted(Comparator.comparingInt(ScrollMode::getOrder))
            .toList();
    }
}
