package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.GridSize;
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
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.MusicTrack.WORLD_1_GRASS_LAND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.ui.editor.component.GridResizeEdge.END;
import static house.x1337.app.smb3.ui.editor.component.GridResizeEdge.START;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * A map resizes around its bottom-left corner by default: rows come and go at the top, columns at the right, and what
 * is on the map keeps its place relative to the bottom row. Set Size picks an edge instead: at the start (top and
 * left) what stays moves down and right; at the end (bottom and right) it stays put. Clearing empties it but keeps
 * what it is.
 */
class WorldMapEditorTabResizeTest {
    private final Tile tile = Tile.builder().id(7).build();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        tab.newMap(64, 9);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Growing adds rows at the top and columns at the right, moving every tile down by the rows added")
    void growingShiftsTilesDown() {
        // Prepare
        tab.getLayer(BACKGROUND).getTiles()[8][0] = tile;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][63] = tile;

        // Execute
        tab.resizeGrid(70, 12);

        // Verify
        assertThat(tab.getDimensions()).isEqualTo(new WorldMapDimensions(70, 12));
        assertThat(tab.getGridSize()).isEqualTo(new GridSize(70, 12));
        assertThat(tab.getLayersBottomToTop()).allSatisfy(layer -> assertThat(layer.getTiles()).hasDimensions(12, 70));
        assertThat(tab.getLayer(BACKGROUND).getTiles()[11][0]).as("The bottom-left tile stays bottom-left")
            .isSameAs(tile);
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[5][63]).isSameAs(tile);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[0][69]).as("A new cell is empty").isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("Shrinking removes rows at the top and columns at the right, moving every tile up by the rows removed")
    void shrinkingShiftsTilesUp() {
        // Prepare
        tab.resizeGrid(80, 20);
        tab.getLayer(DECORATIONS).getTiles()[19][0] = tile;
        tab.getLayer(DECORATIONS).getTiles()[15][10] = tile;

        // Execute
        tab.resizeGrid(64, 9);

        // Verify
        assertThat(tab.getLayer(DECORATIONS).getTiles()).hasDimensions(9, 64);
        assertThat(tab.getLayer(DECORATIONS).getTiles()[8][0]).isSameAs(tile);
        assertThat(tab.getLayer(DECORATIONS).getTiles()[4][10]).isSameAs(tile);
    }

    @Test
    @DisplayName("Growing at the start adds rows at the top and columns at the left, moving everything down and right")
    void growingAtTheStartShiftsDownAndRight() {
        // Prepare
        tab.getLayer(BACKGROUND).getTiles()[0][0] = tile;
        tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements().add(new EnemyPlacement("npc", 16, 32));
        tab.putLevel(Level.builder().anchor(TILE).cell(of(5, 4)).number(1).build());

        // Execute
        tab.resizeGrid(70, 12, START);

        // Verify
        assertThat(tab.getLayer(BACKGROUND).getTiles()[3][6]).isSameAs(tile);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[0][0]).isSameAs(NULL_TILE);
        assertThat(tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements())
            .containsExactly(new EnemyPlacement("npc", 7 * TILE_SPRITE_SIZE, 5 * TILE_SPRITE_SIZE));
        assertThat(tab.getLevels().getFirst().getCell()).isEqualTo(of(11, 7));
    }

    @Test
    @DisplayName("Growing at the end adds rows at the bottom and columns at the right, and nothing moves")
    void growingAtTheEndMovesNothing() {
        // Prepare
        tab.getLayer(BACKGROUND).getTiles()[8][63] = tile;

        // Execute
        tab.resizeGrid(70, 12, END);

        // Verify
        assertThat(tab.getLayer(BACKGROUND).getTiles()).hasDimensions(12, 70);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[8][63]).isSameAs(tile);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[11][69]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("Shrinking at the start cuts the top rows and the left columns; at the end, the bottom and the right")
    void theCutFollowsTheEdge() {
        // Prepare
        tab.getLayer(BACKGROUND).getTiles()[0][0] = tile;
        tab.getLayer(BACKGROUND).getTiles()[8][63] = tile;
        tab.getLayer(BACKGROUND).getTiles()[4][30] = tile;

        // Execute
        final Map<String, List<Coordinates>> atTheStart = tab.findContentCutBy(60, 7, START);
        final Map<String, List<Coordinates>> atTheEnd = tab.findContentCutBy(60, 7, END);
        tab.resizeGrid(60, 7, START);

        // Verify
        assertThat(atTheStart.get(BACKGROUND.getLabel())).containsExactly(of(0, 0));
        assertThat(atTheEnd.get(BACKGROUND.getLabel())).containsExactly(of(63, 8));
        assertThat(tab.getLayer(BACKGROUND).getTiles()[2][26]).as("Moved up 2 and left 4").isSameAs(tile);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[6][59]).isSameAs(tile);
    }

    @Test
    @DisplayName("Placements move down by the rows added, in pixels, and those left outside are dropped")
    void placementsFollowTheBottomRow() {
        // Prepare
        final List<EnemyPlacement> placements = tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements();
        placements.add(new EnemyPlacement("kept", 3, 8 * TILE_SPRITE_SIZE + 2));
        placements.add(new EnemyPlacement("cut", 63 * TILE_SPRITE_SIZE, 0));

        // Execute
        tab.resizeGrid(64, 11);
        tab.resizeGrid(60, 11);

        // Verify
        assertThat(tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements())
            .containsExactly(new EnemyPlacement("kept", 3, 10 * TILE_SPRITE_SIZE + 2));
    }

    @Test
    @DisplayName("A shrink lists every non-empty cell and placement it would cut, per layer, top to bottom")
    void theCutContentIsListedPerLayer() {
        // Prepare
        tab.getLayer(BACKGROUND).getTiles()[5][63] = tile;
        tab.getLayer(BACKGROUND).getTiles()[0][2] = tile;
        tab.getLayer(BACKGROUND).getTiles()[8][0] = tile;
        tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements()
            .add(new EnemyPlacement("npc", 4 * TILE_SPRITE_SIZE, TILE_SPRITE_SIZE + 3));

        // Execute
        final Map<String, List<Coordinates>> cut = tab.findContentCutBy(60, 7);

        // Verify
        assertThat(cut.keySet()).containsExactly(BACKGROUND.getLabel(), ACTIVE_MAP_OBJECTS.getLabel());
        assertThat(cut.get(BACKGROUND.getLabel())).as("Row 1 and up go, and column 60 and right")
            .containsExactly(of(2, 0), of(63, 5));
        assertThat(cut.get(ACTIVE_MAP_OBJECTS.getLabel())).containsExactly(of(4, 1));
    }

    @Test
    @DisplayName("Growing, or shrinking over empty cells only, cuts nothing")
    void nothingIsCutOverEmptyCells() {
        // Prepare
        tab.resizeGrid(80, 20);
        tab.getLayer(BACKGROUND).getTiles()[19][0] = tile;

        // Execute & Verify
        assertThat(tab.findContentCutBy(100, 30)).isEmpty();
        assertThat(tab.findContentCutBy(64, 9)).isEmpty();
    }

    @Test
    @DisplayName("Clearing empties every layer and its placements, and keeps the map's id, properties and size")
    void clearingKeepsTheIdentity() {
        // Prepare
        tab.setMapId("world-1");
        tab.setMapTitle("World 1");
        tab.setMapDescription("Grass Land");
        tab.setBackgroundMusic(WORLD_1_GRASS_LAND);
        tab.resizeGrid(70, 10);
        tab.getLayer(BACKGROUND).getTiles()[1][1] = tile;
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[9][69] = tile;
        tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements().add(new EnemyPlacement("npc", 0, 0));

        // Execute
        tab.clearMap();

        // Verify
        assertThat(tab.getLayersBottomToTop()).allSatisfy(layer -> {
            assertThat(layer.getTiles()).hasDimensions(10, 70);
            assertThat(Arrays.stream(layer.getTiles()).flatMap(Arrays::stream)).containsOnly(NULL_TILE);
            assertThat(layer.getEnemyPlacements()).isEmpty();
        });
        assertThat(tab.getMapId()).isEqualTo("world-1");
        assertThat(tab.getMapTitle()).isEqualTo("World 1");
        assertThat(tab.getMapDescription()).isEqualTo("Grass Land");
        assertThat(tab.getBackgroundMusic()).isEqualTo(WORLD_1_GRASS_LAND);
        assertThat(tab.toWorldMap().getId()).isEqualTo("world-1");
    }
}
