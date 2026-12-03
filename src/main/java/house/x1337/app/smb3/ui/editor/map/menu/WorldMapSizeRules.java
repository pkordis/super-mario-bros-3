package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.component.GridSizeRules;

import java.util.Optional;

@Singleton
public class WorldMapSizeRules implements GridSizeRules {
    static final int MIN_COLUMNS = 14;
    static final int MIN_ROWS = 9;
    static final int MAX_COLUMNS = 256;
    static final int MAX_ROWS = 256;

    @Override
    public Optional<String> validate(final int columns, final int rows) {
        if (columns < MIN_COLUMNS || rows < MIN_ROWS) {
            return Optional.of("A map is at least %d columns by %d rows.".formatted(MIN_COLUMNS, MIN_ROWS));
        }
        if (columns > MAX_COLUMNS || rows > MAX_ROWS) {
            return Optional.of("A map is at most %d columns by %d rows.".formatted(MAX_COLUMNS, MAX_ROWS));
        }
        return Optional.empty();
    }

    @Override
    public String describe() {
        return "%d to %d columns, %d to %d rows.".formatted(MIN_COLUMNS, MAX_COLUMNS, MIN_ROWS, MAX_ROWS);
    }
}
