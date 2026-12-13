package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.LevelService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.LastEdited;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.MusicTrack.WORLD_1_GRASS_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A stored map has at most one tab: opening it again focuses that tab, until the tab is closed. New maps are only
 * tracked once saved.
 */
class WorldMapTabsTest {
    private final EditorTabSystem editorTabSystem = mock(EditorTabSystem.class);
    private final WorldMapService worldMapService = mock(WorldMapService.class);
    private final LevelService levelService = mock(LevelService.class);
    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);
    private final WorldMapTabs worldMapTabs = new WorldMapTabs(
        editorTabSystem,
        worldMapService,
        levelService,
        levelSceneService
    );
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(EditorTabSystem.class)).thenReturn(editorTabSystem);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(WorldMapTabs.class)).thenReturn(worldMapTabs);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(WorldMapEditorTab.class))
            .thenAnswer(invocation -> new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter()));
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Opening a stored map opens a tab holding it, tracked under its id")
    void openingAMapTracksItsTab() {
        // Execute
        final WorldMapEditorTab tab = worldMapTabs.open(storedMap("world-1"));

        // Verify
        verify(editorTabSystem).addTab(tab);
        assertThat(tab.getMapId()).isEqualTo("world-1");
        assertThat(tab.resolveTitle()).isEqualTo("World 1");
        assertThat(worldMapTabs.getTrackedTab("world-1")).contains(tab);
    }

    @Test
    @DisplayName("Opening a map whose tab is open focuses that tab instead of opening another")
    void openingAnOpenMapFocusesItsTab() {
        // Prepare
        final WorldMapEditorTab tab = worldMapTabs.open(storedMap("world-1"));
        when(editorTabSystem.select(tab)).thenReturn(true);

        // Execute
        final WorldMapEditorTab again = worldMapTabs.open(storedMap("world-1"));

        // Verify
        assertThat(again).isSameAs(tab);
        verify(editorTabSystem).select(tab);
        verify(editorTabSystem).addTab(any());
    }

    @Test
    @DisplayName("Closing a world map tab forgets its map")
    void closingForgetsTheMap() {
        // Prepare
        final WorldMapEditorTab tab = worldMapTabs.open(storedMap("world-1"));

        // Execute
        tab.onClose();

        // Verify
        assertThat(worldMapTabs.getTrackedTab("world-1")).isEmpty();
    }

    @Test
    @DisplayName("A new map opens in a new tab of the chosen size, untitled and not tracked")
    void aNewMapOpensUntracked() {
        // Execute
        worldMapTabs.openNew(80, 12);

        // Verify
        final ArgumentCaptor<WorldMapEditorTab> added = ArgumentCaptor.forClass(WorldMapEditorTab.class);
        verify(editorTabSystem).addTab(added.capture());
        assertThat(added.getValue().getDimensions()).isEqualTo(new WorldMapDimensions(80, 12));
        assertThat(added.getValue().getMapId()).isNull();
        assertThat(added.getValue().resolveTitle()).isEqualTo("Untitled Map");
        assertThat(worldMapTabs.getTrackedTab(null)).isEmpty();
    }

    @Test
    @DisplayName("An imported map opens in a new tab of the image's size, with its tiles routed, and not tracked")
    void anImportedMapOpensUntracked() {
        // Prepare
        final Tile land = Tile.builder().id(2000).type(MAP_LAND).build();
        final Tile[][] grid = new Tile[10][70];
        for (final Tile[] row : grid) {
            Arrays.fill(row, land);
        }

        // Execute
        worldMapTabs.openImport(new TileImportResult(grid, 10, 70, List.of(land)));

        // Verify
        final ArgumentCaptor<WorldMapEditorTab> added = ArgumentCaptor.forClass(WorldMapEditorTab.class);
        verify(editorTabSystem).addTab(added.capture());
        assertThat(added.getValue().getDimensions()).isEqualTo(new WorldMapDimensions(70, 10));
        assertThat(added.getValue().getLayer(BACKGROUND).getTiles()[9][69]).isSameAs(land);
        assertThat(added.getValue().getMapId()).isNull();
        assertThat(worldMapTabs.getTrackedTab(null)).isEmpty();
    }

    @Test
    @DisplayName("Saving stores the map with its properties, world number included, and tracks the tab under its id")
    void savingStoresAndTracks() {
        // Prepare
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());

        // Execute
        worldMapTabs.save(tab, 3, "World 1", "Grass Land", WORLD_1_GRASS_LAND);

        // Verify
        final ArgumentCaptor<WorldMap> saved = ArgumentCaptor.forClass(WorldMap.class);
        verify(worldMapService).save(saved.capture());
        assertThat(saved.getValue().getNumber()).isEqualTo(3);
        assertThat(tab.getMapNumber()).isEqualTo(3);
        assertThat(saved.getValue().getTitle()).isEqualTo("World 1");
        assertThat(saved.getValue().getDescription()).isEqualTo("Grass Land");
        assertThat(saved.getValue().getBackgroundMusic()).isEqualTo(WORLD_1_GRASS_LAND);
        assertThat(tab.getMapId()).isEqualTo(saved.getValue().getId());
        assertThat(tab.resolveTitle()).isEqualTo("World 1");
        assertThat(worldMapTabs.getTrackedTab(saved.getValue().getId())).contains(tab);
    }

    @Test
    @DisplayName("Saving a stored map again keeps its id")
    void savingAgainKeepsTheId() {
        // Prepare
        final WorldMapEditorTab tab = worldMapTabs.open(storedMap("world-1"));

        // Execute
        worldMapTabs.save(tab, 1, "World 1 (edited)", null, null);

        // Verify
        final ArgumentCaptor<WorldMap> saved = ArgumentCaptor.forClass(WorldMap.class);
        verify(worldMapService).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo("world-1");
    }

    @Test
    @DisplayName("Saving a cleared map overwrites the stored map, now empty, under the same id and title")
    void savingAClearedMapOverwritesIt() {
        // Prepare
        final WorldMap stored = storedMap("world-1");
        final Tile tile = Tile.builder().id(7).build();
        stored.getLayer(BACKGROUND).getTiles()[3][5] = tile;
        final WorldMapEditorTab tab = worldMapTabs.open(stored);

        // Execute
        tab.clearMap();
        worldMapTabs.save(
            tab,
            tab.getMapNumber(),
            tab.getMapTitle(),
            tab.getMapDescription(),
            tab.getBackgroundMusic()
        );

        // Verify
        final ArgumentCaptor<WorldMap> saved = ArgumentCaptor.forClass(WorldMap.class);
        verify(worldMapService).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo("world-1");
        assertThat(saved.getValue().getTitle()).isEqualTo("World 1");
        assertThat(saved.getValue().getLayer(BACKGROUND).getTiles()[3][5]).isSameAs(NULL_TILE);
        assertThat(worldMapTabs.getTrackedTab("world-1")).contains(tab);
    }

    @Test
    @DisplayName("Opening a stored map loads its Levels and the scene titles they show")
    void openingAMapLoadsItsLevels() {
        // Prepare
        final Level level = Level.builder().worldMapId("world-1").anchor(TILE).cell(of(1, 2)).number(1).build();
        when(levelService.findByWorldMapId("world-1")).thenReturn(List.of(level));
        when(levelSceneService.findTitlesById()).thenReturn(Map.of("scene-1", "World 1-1"));

        // Execute
        final WorldMapEditorTab tab = worldMapTabs.open(storedMap("world-1"));

        // Verify
        assertThat(tab.getLevels()).containsExactly(level);
        assertThat(tab.getLevelSceneTitles()).containsEntry("scene-1", "World 1-1");
    }

    @Test
    @DisplayName("Saving a map stores its Levels where they now stand, under the map's id")
    void savingStoresTheLevels() {
        // Prepare
        final WorldMapEditorTab tab = worldMapTabs.open(storedMap("world-1"));
        final Level level = Level.builder().worldMapId("world-1").anchor(TILE).cell(of(1, 2)).number(1).build();
        tab.putLevel(level);

        // Execute
        worldMapTabs.save(tab, 1, "World 1", null, null);

        // Verify
        verify(levelService).replaceAll("world-1", List.of(level));
    }

    @Test
    @DisplayName("The last edited map is reported with when it was saved, and opens in a tab when asked")
    void theLastEditedMapIsReported() {
        // Prepare
        final WorldMap stored = storedMap("world-1");
        when(worldMapService.findLastEdited()).thenReturn(Optional.of(stored));

        // Execute
        final LastEdited lastEdited = worldMapTabs.findLastEdited().orElseThrow();

        // Verify
        verify(editorTabSystem, never()).addTab(any());
        assertThat(lastEdited.updatedAt()).isEqualTo(500L);
        assertThat(((WorldMapEditorTab) lastEdited.opener().get()).getMapId()).isEqualTo("world-1");
        verify(editorTabSystem).addTab(any());
    }

    @Test
    @DisplayName("With no map stored there is nothing to reopen")
    void noMapNothingToReopen() {
        // Prepare
        when(worldMapService.findLastEdited()).thenReturn(Optional.empty());

        // Execute & Verify
        assertThat(worldMapTabs.findLastEdited()).isEmpty();
    }

    private WorldMap storedMap(final String id) {
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        final WorldMap blank = tab.toWorldMap();
        blank.setId(id);
        blank.setTitle("World 1");
        blank.setUpdatedAt(500L);
        return blank;
    }
}
