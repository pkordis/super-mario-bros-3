package house.x1337.app.smb3.ui.editor.level.enemy.create;

import house.x1337.app.smb3.ui.editor.level.enemy.create.EnemyTilesGridPanel.Tool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.event.MouseEvent.BUTTON1;
import static java.awt.event.MouseEvent.MOUSE_PRESSED;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The magnified parts grid: 8 panel pixels per sprite pixel, so a part is 128 panel pixels square. The pixel remover
 * clears the same-coloured area a click falls on; the tests that need two areas split red parts with a blue column
 * of pixels at x 3 of the top-left part.
 */
class EnemyTilesGridPanelTest {
    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;
    private static final int BLUE_COLUMN = 3;

    private final EnemyTilesGridPanel panel = new EnemyTilesGridPanel();

    @Test
    @DisplayName("The editor grid starts with the rendering starter on the lower-left tile")
    void gridPanelDefaultsToLowerLeft() {
        // Execute
        panel.render(redParts(3, 2));

        // Verify - an enemy is anchored where it meets the ground
        assertThat(panel.getRenderingStarter()).isEqualTo(of(0, 2));
    }

    @Test
    @DisplayName("A click with the rendering starter tool moves it to the clicked tile, and clears no pixel")
    void renderingStarterToolMovesTheStarter() {
        // Prepare
        final int[][][] parts = redParts(2, 2);
        panel.render(parts, of(0, 1));

        // Execute
        press(128 + 20, 20);

        // Verify
        assertThat(panel.getRenderingStarter()).isEqualTo(of(1, 0));
        assertThat(parts[0][1]).containsOnly(RED);
    }

    @Test
    @DisplayName("The pixel remover clears the clicked pixel and every same-coloured pixel joined to it, and no more")
    void pixelRemoverClearsTheJoinedArea() {
        // Prepare
        final int[][][] parts = splitParts();
        panel.render(parts, of(0, 0));
        panel.setTool(Tool.PIXEL_REMOVER);

        // Execute - sprite pixel (0, 0), left of the blue column
        press(1, 1);

        // Verify
        final int[] left = parts[0][0];
        for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
            for (int x = 0; x < TILE_SPRITE_SIZE; x++) {
                final int expected = x < BLUE_COLUMN ? 0 : x == BLUE_COLUMN ? BLUE : RED;
                assertThat(left[y * TILE_SPRITE_SIZE + x]).as("Left part at (%d, %d)", x, y).isEqualTo(expected);
            }
        }
        assertThat(parts[0][1]).as("Not joined to the clicked pixel").containsOnly(RED);
        assertThat(panel.getRenderingStarter()).as("The starter stays").isEqualTo(of(0, 0));
    }

    @Test
    @DisplayName("The area the pixel remover clears runs on across the parts")
    void pixelRemoverCrossesParts() {
        // Prepare
        final int[][][] parts = splitParts();
        panel.render(parts, of(0, 0));
        panel.setTool(Tool.PIXEL_REMOVER);

        // Execute - panel pixel (128 + 5 * 8 + 1, 9 * 8 + 1) is sprite pixel (5, 9) of the right part
        press(128 + 41, 73);

        // Verify
        assertThat(parts[0][1]).containsOnly(0);
        assertThat(parts[0][0][BLUE_COLUMN + 1]).as("Right of the blue column, joined over the part edge").isZero();
        assertThat(parts[0][0][0]).as("Left of the blue column").isEqualTo(RED);
        assertThat(parts[0][0][BLUE_COLUMN]).isEqualTo(BLUE);
    }

    @Test
    @DisplayName("A pixel remover click on a transparent pixel clears nothing")
    void pixelRemoverIgnoresTransparentPixels() {
        // Prepare
        final int[][][] parts = splitParts();
        panel.render(parts, of(0, 0));
        panel.setTool(Tool.PIXEL_REMOVER);
        press(1, 1);
        final int[] before = parts[0][1].clone();

        // Execute - sprite pixel (1, 1), cleared by the first click
        press(9, 9);

        // Verify
        assertThat(parts[0][1]).isEqualTo(before);
        assertThat(parts[0][0][BLUE_COLUMN]).isEqualTo(BLUE);
    }

    @Test
    @DisplayName("Parts that share one pixel array lose a cleared pixel together")
    void sharedPartsLoseThePixelTogether() {
        // Prepare - the same tile on both cells of the top row
        final int[][][] parts = redParts(2, 2);
        parts[0][1] = parts[0][0];
        panel.render(parts, of(0, 1));
        panel.setTool(Tool.PIXEL_REMOVER);

        // Execute
        press(0, 0);

        // Verify
        assertThat(parts[0][1][0]).isZero();
    }

    @Test
    @DisplayName("A hidden rendering starter is not drawn and a click does not move it")
    void aHiddenRenderingStarterIsNeitherDrawnNorMoved() {
        // Prepare
        panel.render(redParts(1, 1));
        final int shownCorner = cornerColourOf(panel);
        panel.hideRenderingStarter();

        // Execute
        press(20, 20);
        final int hiddenCorner = cornerColourOf(panel);

        // Verify
        assertThat(shownCorner).as("The marker's border, while shown").isNotEqualTo(RED);
        assertThat(hiddenCorner).as("The part itself, once hidden").isEqualTo(RED);
        assertThat(panel.isShowingRenderingStarter()).isFalse();
        assertThat(panel.getRenderingStarter()).isEqualTo(of(0, 0));
        assertThat(panel.getCursor().getType()).isEqualTo(Cursor.DEFAULT_CURSOR);
    }

    @Test
    @DisplayName("With the rendering starter hidden the pixel remover still clears pixels")
    void aHiddenRenderingStarterLeavesThePixelRemover() {
        // Prepare
        final int[][][] parts = redParts(1, 1);
        panel.render(parts);
        panel.hideRenderingStarter();
        panel.setTool(Tool.PIXEL_REMOVER);

        // Execute
        press(0, 0);

        // Verify
        assertThat(parts[0][0][0]).isZero();
        assertThat(panel.getCursor().getType()).isEqualTo(Cursor.CROSSHAIR_CURSOR);
    }

    private int cornerColourOf(final EnemyTilesGridPanel gridPanel) {
        gridPanel.setSize(gridPanel.getPreferredSize());
        final BufferedImage image = new BufferedImage(gridPanel.getWidth(), gridPanel.getHeight(), TYPE_INT_ARGB);
        final Graphics2D graphics = image.createGraphics();
        gridPanel.paint(graphics);
        graphics.dispose();
        return image.getRGB(3, 3);
    }

    private void press(final int x, final int y) {
        panel.getMouseListeners()[0].mousePressed(new MouseEvent(panel, MOUSE_PRESSED, 0, 0, x, y, 1, false, BUTTON1));
    }

    private int[][][] redParts(final int rows, final int columns) {
        final int[][][] parts = new int[rows][columns][];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                parts[row][column] = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
                Arrays.fill(parts[row][column], RED);
            }
        }
        return parts;
    }

    private int[][][] splitParts() {
        final int[][][] parts = redParts(1, 2);
        for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
            parts[0][0][y * TILE_SPRITE_SIZE + BLUE_COLUMN] = BLUE;
        }
        return parts;
    }
}
