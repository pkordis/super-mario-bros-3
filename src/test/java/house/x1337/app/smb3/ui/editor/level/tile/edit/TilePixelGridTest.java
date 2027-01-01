package house.x1337.app.smb3.ui.editor.level.tile.edit;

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
 * The magnified tile of the tile editor: 10 panel pixels per tile pixel, each over a checkerboard cell whose top-left
 * quarter is light (204 gray) and top-right quarter dark (153 gray).
 */
class TilePixelGridTest {
    private final TilePixelGrid grid = new TilePixelGrid();

    @Test
    @DisplayName("A semi-transparent pixel shows the checkerboard through its color")
    void aSemiTransparentPixelShowsTheCheckerboard() {
        // Prepare
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, 0x80FF0000);
        grid.loadPixels(pixels, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE);

        // Execute
        grid.setSize(grid.getPreferredSize());
        final BufferedImage painted = new BufferedImage(grid.getWidth(), grid.getHeight(), TYPE_INT_ARGB);
        final Graphics2D graphics = painted.createGraphics();
        grid.paint(graphics);
        graphics.dispose();

        // Verify - about half of each checker gray is left in the green channel
        assertThat(new Color(painted.getRGB(2, 2)).getGreen()).as("Over the light quarter").isCloseTo(102, within(2));
        assertThat(new Color(painted.getRGB(7, 2)).getGreen()).as("Over the dark quarter").isCloseTo(76, within(2));
    }
}
