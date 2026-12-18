package house.x1337.app.smb3.game.text;

import house.x1337.app.smb3.enumeration.DialogFontGlyph;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import static house.x1337.app.smb3.game.text.DialogFont.BLACK;
import static house.x1337.app.smb3.game.text.DialogFont.GLYPH_SIZE;
import static org.assertj.core.api.Assertions.assertThat;

/** The dialog font is black ink on transparent paper, and writes its ink over any picture, in any colour. */
class DialogFontTest {
    private static final int PAPER = 0xFF336699;
    private static final int WIDTH = 20;

    private final DialogFont font = new DialogFont();

    @Test
    @DisplayName("Every glyph file is 8 x 8 of opaque black ink and fully transparent paper")
    void everyGlyphIsBlackOnTransparent() throws IOException {
        for (final DialogFontGlyph glyph : DialogFontGlyph.values()) {
            // Prepare
            final BufferedImage image = read(glyph);

            // Execute
            final int[] pixels = image.getRGB(0, 0, GLYPH_SIZE, GLYPH_SIZE, null, 0, GLYPH_SIZE);

            // Verify
            assertThat(image.getWidth()).as(glyph.name()).isEqualTo(GLYPH_SIZE);
            assertThat(image.getHeight()).as(glyph.name()).isEqualTo(GLYPH_SIZE);
            assertThat(Arrays.stream(pixels).filter(pixel -> pixel != BLACK && pixel >>> 24 != 0))
                .as("%s has only black ink and transparent paper", glyph.name())
                .isEmpty();
        }
    }

    @Test
    @DisplayName("Writing puts black ink over the picture and leaves the paper's pixels as they were")
    void writingPutsInkOverThePicture() {
        // Prepare
        final int[] pixels = picture();

        // Execute
        font.write(pixels, WIDTH, 'P', 2, 3);

        // Verify
        assertThat(Arrays.stream(pixels).filter(pixel -> pixel == BLACK).count()).as("Some ink").isPositive();
        assertThat(Arrays.stream(pixels).allMatch(pixel -> pixel == BLACK || pixel == PAPER)).isTrue();
        assertThat(pixels[0]).as("Outside the glyph").isEqualTo(PAPER);
    }

    @Test
    @DisplayName("The ink takes the colour given, and a space or an unknown character writes nothing")
    void theInkTakesTheColourGiven() {
        // Prepare
        final int[] coloured = picture();
        final int[] blank = picture();

        // Execute
        font.write(coloured, WIDTH, 'P', 0, 0, 0xFFFF0000);
        font.write(blank, WIDTH, ' ', 0, 0);
        font.write(blank, WIDTH, '#', 0, 0);

        // Verify
        assertThat(Arrays.stream(coloured).filter(pixel -> pixel == 0xFFFF0000).count()).isPositive();
        assertThat(blank).containsOnly(PAPER);
        assertThat(font.canWrite('#')).isFalse();
    }

    @Test
    @DisplayName("Ink that falls outside the picture is left out")
    void inkOutsideThePictureIsLeftOut() {
        // Prepare
        final int[] pixels = picture();

        // Execute
        font.write(pixels, WIDTH, 'P', WIDTH - 2, -4);

        // Verify
        assertThat(pixels).hasSize(WIDTH * WIDTH);
    }

    private int[] picture() {
        final int[] pixels = new int[WIDTH * WIDTH];
        Arrays.fill(pixels, PAPER);
        return pixels;
    }

    private BufferedImage read(final DialogFontGlyph glyph) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/font/dialog/" + glyph.getFilename() + ".png")) {
            return ImageIO.read(input);
        }
    }
}
