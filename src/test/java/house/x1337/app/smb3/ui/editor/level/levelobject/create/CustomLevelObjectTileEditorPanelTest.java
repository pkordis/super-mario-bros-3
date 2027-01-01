package house.x1337.app.smb3.ui.editor.level.levelobject.create;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * The magnified tile of a new custom object: 10 panel pixels per tile pixel, each over a checkerboard cell whose
 * top-left quarter is light (204 gray) and top-right quarter dark (153 gray).
 */
class CustomLevelObjectTileEditorPanelTest {
    private static final int HALF_TRANSPARENT_RED = 0x80FF0000;
    private static final int OPAQUE_RED = 0xFFFF0000;

    private final CustomLevelObjectTileEditorPanel panel = new CustomLevelObjectTileEditorPanel();

    @Test
    @DisplayName("A semi-transparent pixel shows the checkerboard through its color")
    void aSemiTransparentPixelShowsTheCheckerboard() {
        // Prepare
        panel.render(filledWith(HALF_TRANSPARENT_RED));

        // Execute
        final BufferedImage painted = paint();

        // Verify - about half of each checker gray is left in the green channel
        final Color overLight = new Color(painted.getRGB(2, 2));
        final Color overDark = new Color(painted.getRGB(7, 2));
        assertThat(overLight.getGreen()).as("Over the light quarter").isCloseTo(102, within(2));
        assertThat(overDark.getGreen()).as("Over the dark quarter").isCloseTo(76, within(2));
        assertThat(overLight.getRed()).as("The red shows too").isCloseTo(230, within(2));
    }

    @Test
    @DisplayName("An opaque pixel hides the checkerboard")
    void anOpaquePixelHidesTheCheckerboard() {
        // Prepare
        panel.render(filledWith(OPAQUE_RED));

        // Execute
        final BufferedImage painted = paint();

        // Verify
        assertThat(painted.getRGB(2, 2)).isEqualTo(OPAQUE_RED);
        assertThat(painted.getRGB(7, 2)).isEqualTo(OPAQUE_RED);
    }

    @Test
    @DisplayName("The semi-transparent pixels are kept as they are in the pixels the object is created with")
    void theSemiTransparentPixelsAreKept() {
        // Prepare
        final int[] pixels = filledWith(HALF_TRANSPARENT_RED);

        // Execute
        panel.render(pixels);

        // Verify
        assertThat(panel.getWorkingPixels()).containsOnly(HALF_TRANSPARENT_RED);
    }

    private BufferedImage paint() {
        panel.setSize(panel.getPreferredSize());
        final BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), TYPE_INT_ARGB);
        final Graphics2D graphics = image.createGraphics();
        panel.paint(graphics);
        graphics.dispose();
        return image;
    }

    private int[] filledWith(final int argb) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, argb);
        return pixels;
    }
}
