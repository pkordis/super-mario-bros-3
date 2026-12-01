package house.x1337.app.smb3.ui.editor.component;

import java.util.Optional;

/**
 * The sizes a grid of tiles may have, as {@link GridSizeDialog} enforces them.
 */
public interface GridSizeRules {
    /**
     * @return why a grid of this size is refused, or nothing when it is allowed
     */
    Optional<String> validate(int columns, int rows);

    /**
     * The bounds, as the size dialog explains them.
     */
    String describe();
}
