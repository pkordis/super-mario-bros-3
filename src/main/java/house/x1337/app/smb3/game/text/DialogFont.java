package house.x1337.app.smb3.game.text;

import house.x1337.app.smb3.enumeration.DialogFontGlyph;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.DefaultResourceLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The dialog font, for writing into any picture: each {@link DialogFontGlyph} is an 8 x 8 cell of ink on transparent
 * paper. Writing puts the ink over what the picture holds, in black unless another colour is given, and leaves the
 * paper's pixels as they were.
 */
@Slf4j
public final class DialogFont {
    public static final int GLYPH_SIZE = 8;
    public static final int BLACK = 0xFF000000;
    static final String PATH = "classpath:font/dialog/%s.png";

    private final Map<Character, int[]> glyphs = new HashMap<>();

    public DialogFont() {
        for (final DialogFontGlyph glyph : DialogFontGlyph.values()) {
            glyphs.put(glyph.getCharacter(), read(PATH.formatted(glyph.getFilename())));
        }
    }

    public boolean canWrite(final char character) {
        return glyphs.containsKey(character);
    }

    /** Writes {@code character} in black; see {@link #write(int[], int, char, int, int, int)}. */
    public void write(
        final int[] pixels,
        final int width,
        final char character,
        final int left,
        final int top
    ) {
        write(pixels, width, character, left, top, BLACK);
    }

    /**
     * Writes {@code character} with its top left corner at ({@code left}, {@code top}) of a picture {@code width}
     * pixels wide, its pixels row by row from the top. Ink that falls outside the picture, and a character the font
     * does not have, are left out.
     *
     * @param colour the ink's colour, as ARGB
     */
    public void write(
        final int[] pixels,
        final int width,
        final char character,
        final int left,
        final int top,
        final int colour
    ) {
        final int[] glyph = glyphs.get(character);
        if (glyph == null) {
            return;
        }
        final int height = pixels.length / width;
        for (int row = 0; row < GLYPH_SIZE; row++) {
            for (int column = 0; column < GLYPH_SIZE; column++) {
                final int x = left + column;
                final int y = top + row;
                final boolean ink = glyph[row * GLYPH_SIZE + column] >>> 24 != 0;
                if (ink && x >= 0 && x < width && y >= 0 && y < height) {
                    pixels[y * width + x] = colour;
                }
            }
        }
    }

    private int[] read(final String path) {
        try (InputStream input = new DefaultResourceLoader().getResource(path).getInputStream()) {
            final BufferedImage image = ImageIO.read(input);
            return image.getRGB(0, 0, GLYPH_SIZE, GLYPH_SIZE, null, 0, GLYPH_SIZE);
        } catch (final IOException | RuntimeException e) {
            log.error("Failed to load a dialog font glyph: {}", path, e);
            return new int[GLYPH_SIZE * GLYPH_SIZE];
        }
    }
}
