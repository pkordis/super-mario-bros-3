package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.TileType.TOAD_HOUSE_CHEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToadHouseChestFinderTest {
    private static final Tile CHEST = Tile.builder().id(900).type(TOAD_HOUSE_CHEST).build();

    @Test
    @DisplayName("Each two-by-two block of chest tiles is a chest, numbered from the left, side by side ones included")
    void findsEveryChest() {
        // Prepare
        final Tile[][] tiles = new Tile[6][16];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        for (final int column : new int[] {10, 2, 4}) {
            tiles[3][column] = CHEST;
            tiles[3][column + 1] = CHEST;
            tiles[4][column] = CHEST;
            tiles[4][column + 1] = CHEST;
        }
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getLayersBottomToTop()).thenReturn(List.of(
            LevelSceneLayer.builder().type(INTERACTIVE_OBJECTS).visible(true).tiles(tiles).build()
        ));

        // Execute & Verify
        assertThat(new ToadHouseChestFinder().find(levelScene)).containsExactly(
            new ToadHouseChest(0, 2, 3),
            new ToadHouseChest(1, 4, 3),
            new ToadHouseChest(2, 10, 3)
        );
    }
}
