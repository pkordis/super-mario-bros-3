package house.x1337.app.smb3.util.factory;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BORDER;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_WATER;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * An imported world map grid is spread over the layers by type; the Background layer is filled with its dominant tile
 * from 60% of the cells, every other empty cell is the empty tile.
 */
class WorldMapImportRouterTest {
    private static final int COLUMNS = 10;
    private static final int ROWS = 10;

    private final WorldMapImportRouter router = new WorldMapImportRouter();
    private final Tile land = tile(2000, MAP_LAND);
    private final Tile water = tile(2001, MAP_WATER);
    private final Tile path = tile(2002, MAP_PATH);
    private final Tile border = tile(2003, MAP_BORDER);
    private final Tile brick = tile(2004, OBJECT_INTERACTIVE_SINGLE);

    @Test
    @DisplayName("A tile an NPC was made from is placed as that NPC on Active Map Objects, and on no layer as a tile")
    void aTileMadeIntoAnNpcIsPlacedAsTheNpc() {
        // Prepare
        final Tile lock = tile(2005, MAP_PATH);
        lock.setReplacedByEnemyStampId("lock");
        final Tile[][] grid = gridOf(land);
        grid[2][3] = lock;

        // Execute
        final Map<WorldMapLayerType, WorldMapLayer> layers = route(grid);

        // Verify
        assertThat(layers.get(ACTIVE_MAP_OBJECTS).getEnemyPlacements())
            .containsExactly(new EnemyPlacement("lock", 48, 32));
        assertThat(layers.get(PATHS_AND_LEVELS).getTiles()[2][3]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("Each typed tile goes to the layer its type owns on a world map, and every layer shows")
    void typedTilesGoToTheirLayer() {
        // Prepare
        final Tile[][] grid = gridOf(land);
        grid[1][2] = path;
        grid[3][4] = border;
        grid[5][6] = brick;

        // Execute
        final Map<WorldMapLayerType, WorldMapLayer> layers = route(grid);

        // Verify
        assertThat(layers).containsOnlyKeys(WorldMapLayerType.values());
        assertThat(layers.values()).allSatisfy(layer -> {
            assertThat(layer.isVisible()).isTrue();
            assertThat(layer.getTiles()).hasDimensions(ROWS, COLUMNS);
            assertThat(layer.getEnemyPlacements()).isEmpty();
        });
        assertThat(layers.get(PATHS_AND_LEVELS).getTiles()[1][2]).isSameAs(path);
        assertThat(layers.get(DECORATIONS).getTiles()[3][4]).isSameAs(border);
        assertThat(layers.get(ACTIVE_MAP_OBJECTS).getTiles()[5][6]).as("An interactive object").isSameAs(brick);
        assertThat(layers.get(BACKGROUND).getTiles()[0][0]).isSameAs(land);
        assertThat(layers.get(PATHS_AND_LEVELS).getTiles()[0][0]).isSameAs(NULL_TILE);
        assertThat(layers.get(DECORATIONS).getTiles()[1][2]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("Untyped tiles and level scene only types are left out of every layer, and no NPC is placed")
    void untypedAndLevelSceneTilesAreLeftOut() {
        // Prepare
        final Tile[][] grid = gridOf(tile(3000, null));
        grid[0][0] = tile(3001, SOLID);

        // Execute
        final Map<WorldMapLayerType, WorldMapLayer> layers = route(grid);

        // Verify
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            assertThat(cellsOf(layers.get(type).getTiles())).as("%s", type).containsOnly(NULL_TILE);
        }
        assertThat(layers.get(ACTIVE_MAP_OBJECTS).getEnemyPlacements()).isEmpty();
    }

    @Test
    @DisplayName("A background tile covering 60% of the map fills the empty background cells")
    void aDominantBackgroundTileFillsTheLayer() {
        // Prepare
        final Tile[][] grid = gridOf(path);
        fillRows(grid, 0, 6, land);

        // Execute
        final Tile[][] background = route(grid).get(BACKGROUND).getTiles();

        // Verify
        assertThat(cellsOf(background)).containsOnly(land);
    }

    @Test
    @DisplayName("A background tile covering less than 60% of the map fills nothing")
    void aBackgroundTileUnderTheThresholdFillsNothing() {
        // Prepare
        final Tile[][] grid = gridOf(path);
        fillRows(grid, 0, 5, land);
        fillRows(grid, 5, 9, water);

        // Execute
        final Tile[][] background = route(grid).get(BACKGROUND).getTiles();

        // Verify
        assertThat(background[0][0]).isSameAs(land);
        assertThat(background[5][0]).isSameAs(water);
        assertThat(background[9][0]).as("The path row stays empty on the background").isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("A missing grid routes to empty layers")
    void aMissingGridRoutesToEmptyLayers() {
        // Execute
        final Map<WorldMapLayerType, WorldMapLayer> layers = route(null);

        // Verify
        assertThat(cellsOf(layers.get(BACKGROUND).getTiles())).containsOnly(NULL_TILE);
    }

    private Map<WorldMapLayerType, WorldMapLayer> route(final Tile[][] grid) {
        return router.route(grid, new WorldMapDimensions(COLUMNS, ROWS));
    }

    private Tile tile(final int id, final TileType type) {
        return Tile.builder().id(id).type(type).build();
    }

    private Tile[][] gridOf(final Tile fill) {
        final Tile[][] grid = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : grid) {
            Arrays.fill(row, fill);
        }
        return grid;
    }

    private void fillRows(final Tile[][] grid, final int fromRow, final int toRow, final Tile fill) {
        for (int row = fromRow; row < toRow; row++) {
            Arrays.fill(grid[row], fill);
        }
    }

    private List<Tile> cellsOf(final Tile[][] tiles) {
        return Arrays.stream(tiles).flatMap(Arrays::stream).toList();
    }
}
