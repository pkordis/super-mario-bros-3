package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.game.object.level.cable.CableCogLevelObject;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.TileType.BUSH;
import static house.x1337.app.smb3.enumeration.TileType.CABLE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The cables and cogs of a running level, read from its land decorations layer and its terrain. */
class LevelSceneCableNetworkTest {
    private static final int OPAQUE_BLACK = 0xFF000000;

    @Test
    @DisplayName("A cable tile's cable is its pixels that are not transparent, in level pixels")
    void aCableTilesCableIsItsOpaquePixels() {
        // Prepare
        final Tile[][] tiles = emptyTiles();
        tiles[1][2] = tileWithBottomLine(CABLE);
        final LevelSceneCableNetwork network = new LevelSceneCableNetwork(layerOf(tiles), null);

        // Execute
        final List<Coordinates> pixels = network.cablePixelsIn(of(2, 1));

        // Verify
        assertThat(pixels).hasSize(16).allMatch(pixel -> pixel.y() == 31).contains(of(32, 31), of(47, 31));
        assertThat(network.cablePixelsIn(of(3, 1))).as("An empty cell").isEmpty();
        assertThat(network.cablePixelsIn(of(-1, 1))).as("Outside the level").isEmpty();
    }

    @Test
    @DisplayName("Another tile type is never cable, whatever it draws")
    void anotherTileTypeIsNeverCable() {
        // Prepare
        final Tile[][] tiles = emptyTiles();
        tiles[1][2] = tileWithBottomLine(BUSH);
        final LevelSceneCableNetwork network = new LevelSceneCableNetwork(layerOf(tiles), null);

        // Execute & Verify
        assertThat(network.cablePixelsIn(of(2, 1))).isEmpty();
    }
    @Test
    @DisplayName("A cog is a cable cog object of the terrain, which nothing collides with")
    void aCogIsACableCogObject() {
        // Prepare
        final StaticEnvironmentCollisionGrid grid = mock(StaticEnvironmentCollisionGrid.class);
        final CableCogLevelObject cog = new CableCogLevelObject(mock(GameEngine.class), null, of(3, 1));
        when(grid.getLevelObjectAt(of(3, 1))).thenReturn(cog);
        when(grid.getLevelObjectAt(of(4, 1))).thenReturn(EMPTY_LEVEL_OBJECT);
        final LevelSceneCableNetwork network = new LevelSceneCableNetwork(layerOf(emptyTiles()), grid);

        // Execute & Verify
        assertThat(network.isCogAt(of(3, 1))).isTrue();
        assertThat(network.isCogAt(of(4, 1))).isFalse();
        assertThat(cog.isCollidable()).isFalse();
    }

    @Test
    @DisplayName("A cog starts the platform on its cable at once only when its data sets auto to true")
    void aCogWithAutoSetStartsThePlatform() {
        // Prepare
        final StaticEnvironmentCollisionGrid grid = mock(StaticEnvironmentCollisionGrid.class);
        final CableCogLevelObject plain = new CableCogLevelObject(mock(GameEngine.class), null, of(1, 1));
        plain.configure(new LevelObjectData(Map.of()));
        final CableCogLevelObject auto = new CableCogLevelObject(mock(GameEngine.class), null, of(2, 1));
        auto.configure(new LevelObjectData(Map.of("auto", true)));
        final CableCogLevelObject autoAsText = new CableCogLevelObject(mock(GameEngine.class), null, of(3, 1));
        autoAsText.configure(new LevelObjectData(Map.of("auto", "true")));
        when(grid.getLevelObjectAt(of(1, 1))).thenReturn(plain);
        when(grid.getLevelObjectAt(of(2, 1))).thenReturn(auto);
        when(grid.getLevelObjectAt(of(3, 1))).thenReturn(autoAsText);
        when(grid.getLevelObjectAt(of(4, 1))).thenReturn(EMPTY_LEVEL_OBJECT);
        final LevelSceneCableNetwork network = new LevelSceneCableNetwork(layerOf(emptyTiles()), grid);

        // Execute & Verify
        assertThat(network.isAutoStartCogAt(of(1, 1))).as("No auto in the data").isFalse();
        assertThat(network.isAutoStartCogAt(of(2, 1))).isTrue();
        assertThat(network.isAutoStartCogAt(of(3, 1))).as("As the editor stores it").isTrue();
        assertThat(network.isAutoStartCogAt(of(4, 1))).as("No cog").isFalse();
    }

    private Tile tileWithBottomLine(final TileType type) {
        final int[] pixels = new int[16 * 16];
        Arrays.fill(pixels, 15 * 16, 16 * 16, OPAQUE_BLACK);
        return Tile.builder().id(9).type(type).argbData(pixels).build();
    }

    private LevelSceneLayer layerOf(final Tile[][] tiles) {
        return LevelSceneLayer.builder().type(DECORATIONS_LAND).visible(true).tiles(tiles).build();
    }

    private Tile[][] emptyTiles() {
        final Tile[][] tiles = new Tile[3][5];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }
}
