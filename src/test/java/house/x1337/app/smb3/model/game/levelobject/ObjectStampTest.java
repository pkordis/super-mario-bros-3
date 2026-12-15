package house.x1337.app.smb3.model.game.levelobject;

import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.BRICK_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.EMPTY_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.GOOMBA;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

class ObjectStampTest {
    @Test
    @DisplayName("Brick blocks, empty blocks and wooden platforms are the only neutral multi-tiled objects")
    void theNeutralTypes() {
        // Execute
        final List<LevelObjectTypeMultiTiled> neutral = Arrays.stream(LevelObjectTypeMultiTiled.values())
            .filter(LevelObjectTypeMultiTiled::isNeutral)
            .toList();

        // Verify
        assertThat(neutral).containsExactlyInAnyOrder(BRICK_BLOCK, EMPTY_BLOCK, WOODEN_PLATFORM);
    }

    @Test
    @DisplayName("A wooden platform stamp must be three tiles wide and one high; a brick block any size")
    void aWoodenPlatformIsOneByThree() {
        // Execute & Verify
        assertThat(WOODEN_PLATFORM.fitsStampOf(1, 3)).isTrue();
        assertThat(WOODEN_PLATFORM.fitsStampOf(1, 2)).isFalse();
        assertThat(WOODEN_PLATFORM.fitsStampOf(2, 3)).isFalse();
        assertThat(BRICK_BLOCK.fitsStampOf(2, 2)).isTrue();
    }

    @Test
    @DisplayName("A placement covers the stamp's whole grid around its rendering starter part")
    void aPlacementCoversTheWholeGrid() {
        // Prepare
        final ObjectStamp stamp = stamp(WOODEN_PLATFORM, 3, of(2, 0));

        // Execute
        final MultiTileArea cells = stamp.cellsOf(stamp.placedAt(of(7, 4)));

        // Verify
        assertThat(cells).isEqualTo(new MultiTileArea(5, 4, 3, 1));
    }

    @Test
    @DisplayName("A stamp of an enemy type, or of a size its type does not allow, is not well formed")
    void unusableStampsAreNotWellFormed() {
        // Execute & Verify
        assertThat(stamp(WOODEN_PLATFORM, 3, of(0, 0)).isWellFormed()).isTrue();
        assertThat(stamp(WOODEN_PLATFORM, 2, of(0, 0)).isWellFormed()).isFalse();
        assertThat(stamp(GOOMBA, 3, of(0, 0)).isWellFormed()).isFalse();
        assertThat(stamp(WOODEN_PLATFORM, 3, of(3, 0)).isWellFormed()).as("Starter outside the grid").isFalse();
    }

    private ObjectStamp stamp(
        final LevelObjectTypeMultiTiled type,
        final int columns,
        final Coordinates renderingStarter
    ) {
        final Tile[][] tiles = new Tile[1][columns];
        for (int column = 0; column < columns; column++) {
            tiles[0][column] = Tile.builder().id(column + 1).build();
        }
        return ObjectStamp.builder()
            .id("stamp")
            .objectType(type)
            .tiles(tiles)
            .renderingStarter(renderingStarter)
            .build();
    }
}
