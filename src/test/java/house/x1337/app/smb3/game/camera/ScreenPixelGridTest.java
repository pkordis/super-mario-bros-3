package house.x1337.app.smb3.game.camera;

import com.jme3.scene.Node;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * The camera and the sprites share one grid of screen pixels, sized by the viewport's height, so a sprite is always a
 * whole number of screen pixels away from the camera.
 */
class ScreenPixelGridTest {
    private static final float TOLERANCE = 1e-5f;
    private static final int GAME_AREA_HEIGHT_X1 = GAME_TILES_Y * TILE_SPRITE_SIZE;
    private static final int GAME_AREA_HEIGHT_X4 = 4 * GAME_AREA_HEIGHT_X1;

    @Test
    @DisplayName("At x1 a screen pixel is one game pixel, at x4 a quarter of one")
    void thePixelSizeFollowsTheViewportHeight() {
        // Prepare
        final ScreenPixelGrid x1 = new ScreenPixelGrid();
        final ScreenPixelGrid x4 = new ScreenPixelGrid();

        // Execute
        x1.fitViewportHeight(GAME_AREA_HEIGHT_X1);
        x4.fitViewportHeight(GAME_AREA_HEIGHT_X4);

        // Verify
        assertThat(x1.getPixelSize()).isCloseTo(PIXELS_TO_GAME_UNITS, within(TOLERANCE));
        assertThat(x4.getPixelSize()).isCloseTo(PIXELS_TO_GAME_UNITS / 4, within(TOLERANCE));
    }

    @Test
    @DisplayName("A position snaps to the nearest screen pixel")
    void aPositionSnapsToTheNearestScreenPixel() {
        // Prepare
        final ScreenPixelGrid grid = gridAtHeight(GAME_AREA_HEIGHT_X4);
        final float pixel = grid.getPixelSize();

        // Execute & Verify
        assertThat(grid.snap(5 + 0.4f * pixel)).isCloseTo(5, within(TOLERANCE));
        assertThat(grid.snap(5 + 0.6f * pixel)).isCloseTo(5 + pixel, within(TOLERANCE));
        assertThat(grid.snap(-3 - 0.6f * pixel)).isCloseTo(-3 - pixel, within(TOLERANCE));
    }

    @Test
    @DisplayName("Before the viewport is known, and for an empty viewport, positions pass through unchanged")
    void anUnknownViewportLeavesPositionsUnchanged() {
        // Prepare
        final ScreenPixelGrid grid = new ScreenPixelGrid();

        // Execute & Verify
        assertThat(grid.snap(5.123f)).isEqualTo(5.123f);
        grid.fitViewportHeight(0);
        assertThat(grid.snap(5.123f)).isEqualTo(5.123f);
    }

    @Test
    @DisplayName("A snapped sprite is a whole number of screen pixels from the snapped camera, at any window height")
    void theGapBetweenSpriteAndCameraIsWholePixels() {
        for (final int height : new int[] {GAME_AREA_HEIGHT_X4, 600, 733, 1001}) {
            // Prepare
            final ScreenPixelGrid grid = gridAtHeight(height);
            final float pixel = grid.getPixelSize();

            for (int frame = 0; frame < 200; frame++) {
                // Execute - the camera trails the sprite by an amount that is not on the grid
                final float spriteX = 10 + frame * 0.0137f;
                final float cameraX = spriteX - 3.3f + frame * 0.0029f;
                final float gap = (grid.snap(spriteX) - grid.snap(cameraX)) / pixel;

                // Verify
                assertThat(gap)
                    .as("Gap at height %d, frame %d", height, frame)
                    .isCloseTo(Math.round(gap), within(1e-2f));
            }
        }
    }

    @Test
    @DisplayName("Placing a spatial puts X and Y on the grid and keeps Z exact")
    void placingKeepsTheDepthExact() {
        // Prepare
        final ScreenPixelGrid grid = gridAtHeight(GAME_AREA_HEIGHT_X4);
        final Node sprite = new Node("Sprite");
        final float pixel = grid.getPixelSize();

        // Execute
        grid.place(sprite, 2 + 0.7f * pixel, 4 + 0.2f * pixel, 0.123f);

        // Verify
        assertThat(sprite.getLocalTranslation().x).isCloseTo(2 + pixel, within(TOLERANCE));
        assertThat(sprite.getLocalTranslation().y).isCloseTo(4, within(TOLERANCE));
        assertThat(sprite.getLocalTranslation().z).isEqualTo(0.123f);
    }

    private ScreenPixelGrid gridAtHeight(final int viewportHeight) {
        final ScreenPixelGrid grid = new ScreenPixelGrid();
        grid.fitViewportHeight(viewportHeight);
        return grid;
    }
}
