package house.x1337.app.smb3.model.game.enemy;

import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.enemy.EnemyType.PARA_GOOMBA_RED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * An enemy placement is the cell its stamp's rendering starter part is on, kept as that cell's top-left pixel. The
 * stamp is a 3 by 2 Para-Goomba whose rendering starter is the middle of its lower row.
 */
class EnemyPlacementTest {
    private final EnemyStamp stamp = EnemyStamp
        .builder()
        .id("para-goomba")
        .enemyType(PARA_GOOMBA_RED)
        .tiles(new Tile[2][3])
        .renderingStarter(of(1, 1))
        .build();

    @Test
    @DisplayName("Placed on a cell, the rendering starter starts on the cell's top-left pixel")
    void placedOnACell() {
        // Execute
        final EnemyPlacement placement = stamp.placedAt(of(107, 22));

        // Verify
        assertThat(placement).isEqualTo(new EnemyPlacement("para-goomba", 1712, 352));
        assertThat(placement.rendererCell()).isEqualTo(of(107, 22));
    }

    @Test
    @DisplayName("A pixel inside a cell is moved to the cell's top-left")
    void aPixelInsideACellIsMovedToItsTopLeft() {
        // Execute
        final EnemyPlacement placement = new EnemyPlacement("para-goomba", 1719, 367);

        // Verify
        assertThat(placement).isEqualTo(new EnemyPlacement("para-goomba", 1712, 352));
    }

    @Test
    @DisplayName("A placement left of or above the scene's origin is on the cell that holds it")
    void negativePixels() {
        // Execute
        final EnemyPlacement placement = new EnemyPlacement("para-goomba", -1, -17);

        // Verify
        assertThat(placement.rendererCell()).isEqualTo(of(-1, -2));
        assertThat(placement).isEqualTo(new EnemyPlacement("para-goomba", -16, -32));
    }

    @Test
    @DisplayName("A moved placement goes by whole cells")
    void movedByCells() {
        // Prepare
        final EnemyPlacement placement = stamp.placedAt(of(107, 22));

        // Execute
        final EnemyPlacement moved = placement.movedBy(1, -2);

        // Verify
        assertThat(moved.rendererCell()).isEqualTo(of(108, 20));
    }

    @Test
    @DisplayName("The box covers the stamp's whole grid around the rendering starter, empty parts included")
    void boundsCoverTheWholeGrid() {
        // Prepare
        final EnemyPlacement placement = stamp.placedAt(of(107, 22));

        // Execute
        final PixelArea bounds = stamp.boundsOf(placement);

        // Verify - one part to the left and one row up of the rendering starter
        assertThat(bounds).isEqualTo(new PixelArea(1696, 336, 48, 32));
    }
}
