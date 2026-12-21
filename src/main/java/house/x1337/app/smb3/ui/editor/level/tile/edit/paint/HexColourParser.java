package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import java.awt.Color;
import java.util.Optional;
import java.util.regex.Pattern;

/** Reads a color typed as six hex digits, with or without a leading {@code #}. */
public final class HexColourParser {
    private static final Pattern HEX_COLOUR = Pattern.compile("#?[0-9A-Fa-f]{6}");

    public Optional<Color> parse(final String text) {
        if (text == null) {
            return Optional.empty();
        }
        final String trimmed = text.trim();
        if (!HEX_COLOUR.matcher(trimmed).matches()) {
            return Optional.empty();
        }
        final String digits = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
        return Optional.of(new Color(Integer.parseInt(digits, 16)));
    }

    public String format(final Color colour) {
        return String.format("#%06X", colour.getRGB() & 0xFFFFFF);
    }
}
