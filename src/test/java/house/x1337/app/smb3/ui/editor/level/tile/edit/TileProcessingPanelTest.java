package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The tile's pixels with the Tools and Colour Picker panels. The tile is red, with a 2 x 2 blue square at its top-left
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
    @DisplayName("The colour eraser is in use when the panel opens, and clears the touching pixels of one colour")
    void theEraserClearsTheTouchingPixelsOfAColour() {
        // Execute
        panel.paintAt(of(1, 1));

        // Verify
        final int[] pixels = panel.getWorkingPixels();
        assertThat(panel.getToolsPanel().isEraserSelected()).isTrue();
        assertThat(pixels[0]).isZero();
        assertThat(pixels[1]).isZero();
        assertThat(pixels[TILE_SPRITE_SIZE]).isZero();
        assertThat(pixels[TILE_SPRITE_SIZE + 1]).isZero();
        assertThat(pixels[10 * TILE_SPRITE_SIZE + 10]).as("Blue, but not touching").isEqualTo(BLUE);
        assertThat(pixels[2]).isEqualTo(RED);
    }

    @Test
    @DisplayName("A picked colour paints only the pixel clicked, even a transparent one, and turns the eraser off")
    void aPickedColourPaintsOnePixel() {
        // Prepare
        panel.paintAt(of(0, 0));
        panel.getColourPickerPanel().pick(GREEN);

        // Execute
        panel.paintAt(of(0, 0));
        panel.paintAt(of(5, 5));

        // Verify
        final int[] pixels = panel.getWorkingPixels();
        assertThat(panel.getToolsPanel().isEraserSelected()).isFalse();
        assertThat(pixels[0]).isEqualTo(0xFF00FF00);
        assertThat(pixels[1]).as("Erased before the colour was picked").isZero();
        assertThat(pixels[5 * TILE_SPRITE_SIZE + 5]).isEqualTo(0xFF00FF00);
        assertThat(pixels[5 * TILE_SPRITE_SIZE + 6]).isEqualTo(RED);
    }

    @Test
    @DisplayName("Choosing the eraser again drops the picked colour")
    void theEraserDropsThePickedColour() {
        // Prepare
        panel.getColourPickerPanel().pick(GREEN);

        // Execute
        panel.getToolsPanel().getEraserButton().doClick();
        panel.paintAt(of(10, 10));

        // Verify
        assertThat(panel.getColourPickerPanel().getSelected()).isNull();
        assertThat(panel.getToolsPanel().isEraserSelected()).isTrue();
        assertThat(panel.getWorkingPixels()[10 * TILE_SPRITE_SIZE + 10]).isZero();
    }
}
