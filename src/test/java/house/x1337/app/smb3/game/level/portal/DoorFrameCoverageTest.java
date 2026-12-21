package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A door portal on column 3, rows 4 and 5, over its two door tiles on the land decorations, in a wall of one other tile
 * on the static environment; the air is one sky tile everywhere. The moving area, when there is one, covers rows 0 to 7.
 */
class DoorFrameCoverageTest {
    private static final int ROWS = 10;
    private static final int COLUMNS = 6;

    private final DoorFrameCoverage coverage = new DoorFrameCoverage();
    private final Portal door = Portal.builder().type(IN).virtualObjectType(DOOR).coordinates(of(3, 5)).build();
    private final MovingArea area = MovingArea.builder().upperLeft(of(0, 0)).lowerRight(of(5, 7)).build();

    @Test
    @DisplayName("A door that does not move fills its frame and is open")
    void aStillDoorIsOpen() {
        // Prepare
        final LevelScene scene = scene();

        // Execute & Verify
        assertThat(coverage.coveredPixels(scene, door, null, 0)).isEqualTo(32);
        assertThat(coverage.isOpen(scene, door, area, 0)).isTrue();
    }

    @Test
    @DisplayName("A door carried down by the moving area is open while 27 of its frame's 32 rows show it, and no longer")
    void aMovedDoorIsOpenWhileItMostlyFillsItsFrame() {
        // Prepare
        final LevelScene scene = scene();

        // Execute & Verify
        assertThat(coverage.coveredPixels(scene, door, area, 5)).isEqualTo(27);
        assertThat(coverage.isOpen(scene, door, area, 5)).isTrue();
        assertThat(coverage.isOpen(scene, door, area, 6)).as("The wall moved into the frame does not count").isFalse();
        assertThat(coverage.coveredPixels(scene, door, area, 40)).isZero();
    }

    @Test
    @DisplayName("A door painted on the air decorations, as doors were before they moved to the land ones, opens")
    void aDoorOnTheAirDecorationsOpens() {
        // Prepare
        final LevelSceneLayer doors = layer(DECORATIONS_AIR, null, 0);
        doors.getTiles()[4][3] = tile(TileType.DOOR, 501);
        doors.getTiles()[5][3] = tile(TileType.DOOR, 502);
        final LevelScene scene = mock(LevelScene.class);
        when(scene.getLayersBottomToTop()).thenReturn(List.of(doors));

        // Execute & Verify
        assertThat(coverage.isOpen(scene, door, null, 0)).isTrue();
        assertThat(coverage.coveredPixels(scene, door, area, 20))
            .as("The air decorations do not move with the area")
            .isEqualTo(32);
    }

    @Test
    @DisplayName("A portal with nothing painted in its cells is never open")
    void aPortalWithoutADoorIsClosed() {
        // Prepare
        final LevelScene scene = mock(LevelScene.class);
        when(scene.getLayersBottomToTop()).thenReturn(List.of(layer(AIR, TileType.BACKGROUND_COLOR, 1)));

        // Execute & Verify
        assertThat(coverage.isOpen(scene, door, null, 0))
            .as("The sky behind the frame is not a door, as it is drawn everywhere")
            .isFalse();
    }

    private LevelScene scene() {
        final LevelSceneLayer doors = layer(DECORATIONS_LAND, null, 0);
        doors.getTiles()[4][3] = tile(TileType.DOOR, 501);
        doors.getTiles()[5][3] = tile(TileType.DOOR, 502);
        final LevelScene scene = mock(LevelScene.class);
        when(scene.getLayersBottomToTop()).thenReturn(List.of(doors, layer(STATIC_ENVIRONMENT, TileType.SOLID, 7)));
        return scene;
    }

    /** A layer filled with one tile, or left empty for a {@code null} type, with nothing in the door's cells. */
    private LevelSceneLayer layer(final LevelSceneLayerType type, final TileType tileType, final int id) {
        final Tile[][] tiles = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, tileType == null ? NULL_TILE : tile(tileType, id));
        }
        if (type != AIR) {
            tiles[4][3] = NULL_TILE;
            tiles[5][3] = NULL_TILE;
        }
        return LevelSceneLayer.builder().type(type).tiles(tiles).build();
    }

    private Tile tile(final TileType type, final int id) {
        return Tile.builder().id(id).type(type).argbData(new int[256]).build();
    }
}
