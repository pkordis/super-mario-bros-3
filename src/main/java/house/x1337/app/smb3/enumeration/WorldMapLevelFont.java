package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.util.List;

/**
 * The digits drawn on a numbered world map level tile, one constant per digit in order. Each glyph is
 * {@value #WIDTH} x {@value #HEIGHT} pixels, given as rows of {@code #} (lit) and {@code .} (unlit).
 * See kb/world-map-editor.md, "The level number".
 */
@Getter
@GameEnum
public enum WorldMapLevelFont {
    ZERO,
    ONE,
    TWO,
    THREE,
    FOUR,
    FIVE,
    SIX,
    SEVEN,
    EIGHT,
    NINE;

    public static final int WIDTH = 4;
    public static final int HEIGHT = 6;

    private List<String> rows;

    public boolean isLit(final int x, final int y) {
        return rows.get(y).charAt(x) == '#';
    }
}
