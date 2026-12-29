package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.COLOR_ERASER;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.COLOR_FILLER;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.PIXEL_DRAWER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The tile's pixels with the Tools and Color Picker panels. The tile is red, with a 2 x 2 blue square at its top-left
 * corner and one more blue pixel apart from it, at (10, 10).
 */
class TileProcessingPanelTest {
    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;
    private static final Color GREEN = new Color(0x00FF00);

    private final TileProcessingPanel panel = new TileProcessingPanel();

    @BeforeEach
    void prepare() {
        panel.init();
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, RED);
        pixels[0] = BLUE;
        pixels[1] = BLUE;
        pixels[TILE_SPRITE_SIZE] = BLUE;
        pixels[TILE_SPRITE_SIZE + 1] = BLUE;
        pixels[10 * TILE_SPRITE_SIZE + 10] = BLUE;
        final Tile tile = mock(Tile.class);
        when(tile.getDisplayArgbData()).thenReturn(pixels);
        panel.loadTile(tile);
    }

    @Test
    @DisplayName("The color eraser is in use when the panel opens, and clears the touching pixels of one color")
    void theEraserClearsTheTouchingPixelsOfAColour() {
        // Execute
        panel.paintAt(of(1, 1));

        // Verify
        final int[] pixels = panel.getWorkingPixels();
        assertThat(panel.getToolsPanel().selected()).isEqualTo(COLOR_ERASER);
        assertThat(pixels[0]).isZero();
        assertThat(pixels[1]).isZero();
        assertThat(pixels[TILE_SPRITE_SIZE]).isZero();
        assertThat(pixels[TILE_SPRITE_SIZE + 1]).isZero();
        assertThat(pixels[10 * TILE_SPRITE_SIZE + 10]).as("Blue, but not touching").isEqualTo(BLUE);
        assertThat(pixels[2]).isEqualTo(RED);
    }

    @Test
    @DisplayName("A picked color switches the eraser to the pixel drawer, which paints only the pixel clicked, even a "
        + "transparent one")
    void aPickedColourPaintsOnePixel() {
        // Prepare
        panel.paintAt(of(0, 0));
        panel.getColourPickerPanel().pick(GREEN);

        // Execute
        panel.paintAt(of(0, 0));
        panel.paintAt(of(5, 5));

        // Verify
        final int[] pixels = panel.getWorkingPixels();
        assertThat(panel.getToolsPanel().selected()).isEqualTo(PIXEL_DRAWER);
        assertThat(pixels[0]).isEqualTo(0xFF00FF00);
        assertThat(pixels[1]).as("Erased before the color was picked").isZero();
        assertThat(pixels[5 * TILE_SPRITE_SIZE + 5]).isEqualTo(0xFF00FF00);
        assertThat(pixels[5 * TILE_SPRITE_SIZE + 6]).isEqualTo(RED);
    }

    @Test
    @DisplayName("The color filler paints the pixel clicked and every touching pixel of its color")
    void theFillerPaintsTheTouchingPixelsOfAColour() {
        // Prepare
        panel.getToolsPanel().buttonOf(COLOR_FILLER).doClick();
        panel.getColourPickerPanel().pick(GREEN);

        // Execute
        panel.paintAt(of(0, 1));

        // Verify
        final int[] pixels = panel.getWorkingPixels();
        assertThat(panel.getToolsPanel().selected()).as("Picking a color keeps the filler").isEqualTo(COLOR_FILLER);
        assertThat(new int[] {pixels[0], pixels[1], pixels[TILE_SPRITE_SIZE], pixels[TILE_SPRITE_SIZE + 1]})
            .containsOnly(0xFF00FF00);
        assertThat(pixels[10 * TILE_SPRITE_SIZE + 10]).as("Blue, but not touching").isEqualTo(BLUE);
        assertThat(pixels[2]).isEqualTo(RED);
    }

    @Test
    @DisplayName("The color filler fills a transparent area too")
    void theFillerFillsTransparentPixels() {
        // Prepare
        panel.paintAt(of(0, 0));
        panel.getToolsPanel().buttonOf(COLOR_FILLER).doClick();
        panel.getColourPickerPanel().pick(GREEN);

        // Execute
        panel.paintAt(of(1, 1));

        // Verify
        final int[] pixels = panel.getWorkingPixels();
        assertThat(new int[] {pixels[0], pixels[1], pixels[TILE_SPRITE_SIZE], pixels[TILE_SPRITE_SIZE + 1]})
            .containsOnly(0xFF00FF00);
        assertThat(pixels[2]).isEqualTo(RED);
    }

    @Test
    @DisplayName("The color filler and the pixel drawer change nothing until a color is picked")
    void noColourNoPaint() {
        // Execute
        panel.getToolsPanel().buttonOf(COLOR_FILLER).doClick();
        panel.paintAt(of(5, 5));
        panel.getToolsPanel().buttonOf(PIXEL_DRAWER).doClick();
        panel.paintAt(of(0, 0));

        // Verify
        assertThat(panel.getWorkingPixels()[5 * TILE_SPRITE_SIZE + 5]).isEqualTo(RED);
        assertThat(panel.getWorkingPixels()[0]).isEqualTo(BLUE);
    }

    @Test
    @DisplayName("Exactly one tool is pressed at a time, and choosing the eraser keeps the picked color")
    void oneToolAtATime() {
        // Prepare
        panel.getColourPickerPanel().pick(GREEN);

        // Execute
        panel.getToolsPanel().buttonOf(COLOR_FILLER).doClick();
        panel.getToolsPanel().buttonOf(COLOR_ERASER).doClick();
        panel.paintAt(of(10, 10));

        // Verify
        assertThat(Arrays.stream(PixelTool.values()).filter(tool -> panel.getToolsPanel().buttonOf(tool).isSelected()))
            .containsExactly(COLOR_ERASER);
        assertThat(panel.getColourPickerPanel().getSelected()).isEqualTo(GREEN);
        assertThat(panel.getWorkingPixels()[10 * TILE_SPRITE_SIZE + 10]).isZero();
    }
}
