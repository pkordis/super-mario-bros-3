package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_ROCK;
import static house.x1337.app.smb3.enumeration.TileType.MAP_START;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A tile paints only on the world map layer its type owns, and only while that layer shows; a right click empties the
 * cell. A map built from a PNG import routes its tiles to the layers, and again as they get a type.
 */
class WorldMapEditorTabTest {
    private static final TileType PATH_TYPE = MAP_PATH;

    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        tab = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A blank map has the four layers, empty and showing, at the chosen size, Background active")
    void aBlankMapHasEveryLayer() {
        // Execute
        tab.newMap(70, 10);

        // Verify
        assertThat(tab.getDimensions()).isEqualTo(new WorldMapDimensions(70, 10));
        assertThat(tab.getLayersBottomToTop())
            .extracting(WorldMap.WorldMapLayer::getType)
            .containsExactly(BACKGROUND, DECORATIONS, PATHS_AND_LEVELS, ACTIVE_MAP_OBJECTS);
        assertThat(tab.getLayersBottomToTop()).allSatisfy(layer -> {
            assertThat(layer.isVisible()).isTrue();
            assertThat(layer.getTiles()).hasDimensions(10, 70);
            assertThat(layer.getTiles()[9][69]).isSameAs(NULL_TILE);
        });
        assertThat(tab.getActiveLayerType()).isEqualTo(BACKGROUND);
    }

    @Test
    @DisplayName("A tile replaced by another leaves every layer's cells and the import grid to it")
    void aTileIsReplacedEverywhere() {
        // Prepare
        final Tile rock = Tile.builder().id(2005).type(MAP_ROCK).build();
        final Tile path = Tile.builder().id(2006).type(PATH_TYPE).build();
        tab.getLayer(DECORATIONS).getTiles()[1][2] = rock;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[5][6] = rock;

        // Execute
        tab.replaceTile(rock, path);

        // Verify
        assertThat(tab.getLayer(DECORATIONS).getTiles()[1][2]).isSameAs(path);
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[5][6]).isSameAs(path);
        assertThat(tab.countTileCellsOutside(rock.getId(), BACKGROUND)).isZero();
    }

    @Test
    @DisplayName("A tile moved to a layer leaves every other layer, overwriting the cell it lands on")
    void aTileMovesToItsNewLayer() {
        // Prepare
        final Tile rock = Tile.builder().id(2005).type(MAP_ROCK).build();
        final Tile path = Tile.builder().id(2006).type(PATH_TYPE).build();
        tab.getLayer(DECORATIONS).getTiles()[1][2] = rock;
        tab.getLayer(BACKGROUND).getTiles()[3][4] = rock;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[3][4] = path;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[5][6] = rock;
        final int outside = tab.countTileCellsOutside(rock.getId(), PATHS_AND_LEVELS);

        // Execute
        tab.moveTile(rock, PATHS_AND_LEVELS);

        // Verify
        assertThat(outside).as("The cells of the other layers").isEqualTo(2);
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[1][2]).isSameAs(rock);
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[3][4]).as("The path is overwritten").isSameAs(rock);
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[5][6]).isSameAs(rock);
        assertThat(tab.getLayer(DECORATIONS).getTiles()[1][2]).isSameAs(NULL_TILE);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[3][4]).isSameAs(NULL_TILE);
        assertThat(tab.countTileCellsOutside(rock.getId(), PATHS_AND_LEVELS)).isZero();
    }

    @Test
    @DisplayName("The Start tiles are found on every layer, top to bottom then left to right")
    void startTilesAreFoundOnEveryLayer() {
        // Prepare
        final Tile start = Tile.builder().id(2007).type(MAP_START).build();
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[4][9] = start;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[4][2] = start;
        tab.getLayer(BACKGROUND).getTiles()[1][30] = start;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[0][0] = Tile.builder().id(2006).type(PATH_TYPE).build();

        // Execute
        final List<Coordinates> cells = tab.findStartTileCells();

        // Verify
        assertThat(cells).containsExactly(of(30, 1), of(2, 4), of(9, 4));
    }

    @Test
    @DisplayName("A blank map has no Start tile")
    void aBlankMapHasNoStartTile() {
        // Execute & Verify
        assertThat(tab.findStartTileCells()).isEmpty();
    }

    @Test
    @DisplayName("A tile paints on the layer its type owns")
    void aTilePaintsOnItsLayer() {
        // Prepare
        final Tile path = arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute
        tab.paintAt(of(3, 2));

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3]).isSameAs(path);
    }

    @Test
    @DisplayName("A tile does not paint on a layer its type does not own")
    void aTileDoesNotPaintElsewhere() {
        // Prepare
        arm(PATH_TYPE);
        tab.setActiveLayerType(BACKGROUND);

        // Execute
        tab.paintAt(of(3, 2));

        // Verify
        assertThat(tab.getLayer(BACKGROUND).getTiles()[2][3]).isSameAs(NULL_TILE);
        assertThat(tab.canPaintSelectedTile()).isFalse();
    }

    @Test
    @DisplayName("A level scene tile, which owns no world map layer, paints nowhere on a map")
    void aLevelSceneTilePaintsNowhere() {
        // Prepare
        arm(SOLID);

        // Execute & Verify
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            tab.setActiveLayerType(type);
            tab.paintAt(of(0, 0));
            assertThat(tab.getLayer(type).getTiles()[0][0]).as("On %s", type).isSameAs(NULL_TILE);
        }
    }

    @Test
    @DisplayName("Nothing paints on a hidden layer, nor outside the map")
    void hiddenLayersAndOutsideAreLeftAlone() {
        // Prepare
        arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.setLayerVisible(PATHS_AND_LEVELS, false);

        // Execute
        tab.paintAt(of(1, 1));
        tab.setLayerVisible(PATHS_AND_LEVELS, true);
        tab.paintAt(of(64, 0));
        tab.paintAt(of(-1, 0));

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[1][1]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("A right click empties the cell of the active layer only")
    void erasingEmptiesTheActiveLayer() {
        // Prepare
        final Tile path = arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.paintAt(of(3, 2));
        tab.getLayer(BACKGROUND).getTiles()[2][3] = path;

        // Execute
        tab.eraseAt(of(3, 2));

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3]).isSameAs(NULL_TILE);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[2][3]).isSameAs(path);
    }

    @Test
    @DisplayName("A stored map loads into the tab and comes back out unchanged, under its own id")
    void aStoredMapRoundTrips() {
        // Prepare
        final Tile path = arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.paintAt(of(5, 4));
        final WorldMap stored = tab.toWorldMap();
        stored.setId("world-1");
        stored.setTitle("World 1");

        // Execute
        final WorldMapEditorTab other = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
        other.load(stored);
        final WorldMap again = other.toWorldMap();

        // Verify
        assertThat(other.getMapId()).isEqualTo("world-1");
        assertThat(other.resolveTitle()).isEqualTo("World 1");
        assertThat(again.getId()).isEqualTo("world-1");
        assertThat(again.getLayer(PATHS_AND_LEVELS).getTiles()[4][5]).isSameAs(path);
    }

    @Test
    @DisplayName("A tab without a stored title reads Untitled Map")
    void anUntitledMap() {
        // Execute & Verify
        assertThat(tab.resolveTitle()).isEqualTo("Untitled Map");
        tab.setMapTitle("  ");
        assertThat(tab.resolveTitle()).isEqualTo("Untitled Map");
    }

    @Test
    @DisplayName("An import opens a map of the image's size with each typed tile on its layer and nothing stored")
    void anImportRoutesItsTiles() {
        // Prepare
        final Tile land = tile(2000, MAP_LAND);
        final Tile path = tile(2001, MAP_PATH);
        final Tile untyped = tile(2002, null);
        final Tile[][] grid = gridOf(64, 9, land);
        grid[4][10] = path;
        grid[5][11] = untyped;

        // Execute
        tab.loadImport(importOf(grid));

        // Verify
        assertThat(tab.getDimensions()).isEqualTo(new WorldMapDimensions(64, 9));
        assertThat(tab.getMapId()).isNull();
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[4][10]).isSameAs(path);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[4][10])
            .as("The dominant land fills the background under the path")
            .isSameAs(land);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[5][11]).as("The untyped cell is filled too").isSameAs(land);
        assertThat(tab.getLayer(DECORATIONS).getTiles()[5][11]).as("The untyped tile is left out").isSameAs(NULL_TILE);
        assertThat(cellsOf(tab.getLayer(ACTIVE_MAP_OBJECTS).getTiles())).containsOnly(NULL_TILE);
        assertThat(tab.importsTile(2002)).isTrue();
        assertThat(tab.importsTile(9999)).isFalse();
    }

    @Test
    @DisplayName("Typing an imported tile and routing again puts it on its layer; visibility and active layer stay")
    void typingAnImportedTileReRoutesIt() {
        // Prepare
        final Tile land = tile(2000, MAP_LAND);
        final Tile rock = tile(2003, null);
        final Tile[][] grid = gridOf(64, 9, land);
        grid[2][3] = rock;
        tab.loadImport(importOf(grid));
        tab.setLayerVisible(DECORATIONS, false);
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute
        rock.setType(MAP_ROCK);
        tab.reRouteImportedLayers();

        // Verify
        assertThat(tab.getLayer(DECORATIONS).getTiles()[2][3]).isSameAs(rock);
        assertThat(tab.getLayer(DECORATIONS).isVisible()).isFalse();
        assertThat(tab.getActiveLayerType()).isEqualTo(PATHS_AND_LEVELS);
    }

    @Test
    @DisplayName("Clear forgets the import, so routing again leaves the map empty")
    void clearingForgetsTheImport() {
        // Prepare
        final Tile rock = tile(2003, MAP_ROCK);
        tab.loadImport(importOf(gridOf(64, 9, rock)));

        // Execute
        tab.clearMap();
        tab.reRouteImportedLayers();

        // Verify
        assertThat(tab.importsTile(2003)).isFalse();
        assertThat(tab.getLayer(DECORATIONS).getTiles()[0][0]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("A resize moves the import grid with the map, so a later routing keeps the tiles in place")
    void aResizeShiftsTheImportGrid() {
        // Prepare
        final Tile land = tile(2000, MAP_LAND);
        final Tile path = tile(2001, MAP_PATH);
        final Tile[][] grid = gridOf(64, 9, land);
        grid[8][0] = path;
        tab.loadImport(importOf(grid));

        // Execute
        tab.resizeGrid(64, 10);
        tab.reRouteImportedLayers();

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[9][0]).as("The bottom-left cell stays put").isSameAs(path);
    }

    private Tile arm(final TileType type) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        final Tile tile = Tile.builder().id(1042).type(type).argbData(pixels).originalArgbData(pixels).build();
        when(paletteSelectionService.getSelectedTile()).thenReturn(tile);
        return tile;
    }

    private Tile tile(final int id, final TileType type) {
        return Tile.builder().id(id).type(type).build();
    }

    private TileImportResult importOf(final Tile[][] grid) {
        return new TileImportResult(grid, grid.length, grid[0].length, List.of());
    }

    private Tile[][] gridOf(final int columns, final int rows, final Tile fill) {
        final Tile[][] grid = new Tile[rows][columns];
        for (final Tile[] row : grid) {
            Arrays.fill(row, fill);
        }
        return grid;
    }

    private List<Tile> cellsOf(final Tile[][] tiles) {
        return Arrays.stream(tiles).flatMap(Arrays::stream).toList();
    }
}
