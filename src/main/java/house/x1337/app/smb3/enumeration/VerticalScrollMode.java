package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * How a level scene's view moves up and down when the player drives it. {@code order} is the position in the editor's
 * choice. See {@code kb/camera.md}, "Vertical scroll modes".
 */
@Getter
@GameEnum
public enum VerticalScrollMode {
    BOTTOM_LOCKED,
    FREE,
    LOCKED;

    private String label;
    private int order;

    /** @return every mode, in the order the editor offers them */
    public List<VerticalScrollMode> inEditorOrder() {
        return Arrays.stream(values())
            .sorted(Comparator.comparingInt(VerticalScrollMode::getOrder))
            .toList();
    }
}
