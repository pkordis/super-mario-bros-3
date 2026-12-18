package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.map.level.WorldMapLevelEditing;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_CASTLE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_FORTRESS;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PIPE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_SPADE_PANEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_START;
import static house.x1337.app.smb3.enumeration.TileType.MAP_TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Levels sit on level tiles of Paths and Levels or on NPCs of Active Map Objects. Erasing or painting over what holds
 * a Level asks first, and a declined cell keeps both; Levels follow NPC moves, resizing and Clear Map.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WorldMapEditorTabLevelTest {
    private static final Coordinates CELL = of(3, 2);
    private static final Coordinates PIXEL_IN_CELL = of(3 * TILE_SPRITE_SIZE + 5, 2 * TILE_SPRITE_SIZE + 5);

    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final EnemyStamp hammerBro = EnemyStamp.builder()
        .id("hammer")
        .enemyType(HAMMER_BRO)
        .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).context(WORLD_MAP).build()}})
        .renderingStarter(of(0, 0))
        .build();
    private final Tile levelTile = Tile.builder().id(2001).type(MAP_LEVEL).build();
    private WorldMapLevelEditing levelEditing;
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        levelEditing = mock(WorldMapLevelEditing.class);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EnemyStampService.class))
            .thenReturn(enemyStampService);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(WorldMapLevelEditing.class))
            .thenReturn(levelEditing);
        when(enemyStampService.findById(anyString())).thenReturn(Optional.empty());
        when(enemyStampService.findById("hammer")).thenReturn(Optional.of(hammerBro));
        tab = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
        tab.setMapId("world-1");
        tab.setLevelSceneTitles(Map.of("scene-1", "World 1-1"));
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    Stream<TileType> levelTileTypes() {
        return Stream.of(MAP_LEVEL, MAP_CASTLE, MAP_FORTRESS, MAP_TOAD_HOUSE, MAP_PIPE);
    }

    @ParameterizedTest
    @MethodSource("levelTileTypes")
    @DisplayName("Each level tile type holds a Level on Paths and Levels; only the numbered level tile takes a number")
    void levelTilesHoldLevels(final TileType type) {
        // Prepare
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()] = Tile.builder().id(2001).type(type).build();
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute
        final Optional<LevelSpot> spot = tab.findLevelSpotAt(CELL, PIXEL_IN_CELL);

        // Verify
        assertThat(spot).contains(new LevelSpot(TILE, CELL, type == MAP_LEVEL, type == MAP_TOAD_HOUSE));
    }

    @Test
    @DisplayName("Painting a Toad House opens the Level window on it at once; painting it again does not")
    void paintingAToadHouseOpensItsWindow() {
        // Prepare
        final Tile toadHouse = Tile.builder().id(2002).type(MAP_TOAD_HOUSE).build();
        when(paletteSelectionService.getSelectedTile()).thenReturn(toadHouse);
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute
        tab.paintAt(CELL);
        tab.paintAt(CELL);

        // Verify
        verify(levelEditing).openWindow(tab, new LevelSpot(TILE, CELL, false, true));
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()]).isSameAs(toadHouse);
    }

    Stream<TileType> otherTileTypes() {
        return Stream.of(MAP_PATH, MAP_SPADE_PANEL, MAP_START);
    }

    @ParameterizedTest
    @MethodSource("otherTileTypes")
    @DisplayName("Other tiles, the spade panel included, hold no Level")
    void otherTilesHoldNoLevel(final TileType type) {
        // Prepare
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()] = Tile.builder().id(2002).type(type).build();
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute & Verify
        assertThat(tab.findLevelSpotAt(CELL, PIXEL_IN_CELL)).isEmpty();
    }

    @Test
    @DisplayName("A level tile holds a Level only with Paths and Levels active and showing")
    void aLevelTileNeedsItsLayer() {
        // Prepare
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()] = levelTile;

        // Execute
        tab.setActiveLayerType(DECORATIONS);
        final Optional<LevelSpot> otherLayer = tab.findLevelSpotAt(CELL, PIXEL_IN_CELL);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.setLayerVisible(PATHS_AND_LEVELS, false);
        final Optional<LevelSpot> hidden = tab.findLevelSpotAt(CELL, PIXEL_IN_CELL);

        // Verify
        assertThat(otherLayer).isEmpty();
        assertThat(hidden).isEmpty();
    }

    @Test
    @DisplayName("Any NPC under the pointer holds a Level on Active Map Objects, at its cell")
    void anNpcHoldsALevel() {
        // Prepare
        placeNpc();

        // Execute
        final Optional<LevelSpot> spot = tab.findLevelSpotAt(CELL, PIXEL_IN_CELL);
        final Optional<LevelSpot> beside = tab.findLevelSpotAt(of(4, 2), of(4 * TILE_SPRITE_SIZE + 5, 37));

        // Verify
        assertThat(spot).contains(new LevelSpot(NPC, CELL, false));
        assertThat(beside).isEmpty();
    }

    @Test
    @DisplayName("A Level needs a scene, a number from 1 to 99 unique on the map, or 0 off the numbered tile")
    void theLevelRules() {
        // Prepare
        final LevelSpot numbered = new LevelSpot(TILE, CELL, true);
        final LevelSpot plain = new LevelSpot(NPC, CELL, false);
        tab.putLevel(level(TILE, of(1, 1), 5));

        // Execute & Verify
        assertThat(tab.findLevelProblem(level(TILE, CELL, 3).toBuilder().levelSceneId(null).build(), numbered))
            .contains("Choose the level scene the Level starts.");
        assertThat(tab.findLevelProblem(level(TILE, CELL, 0), numbered))
            .contains("The number must be between 1 and 99.");
        assertThat(tab.findLevelProblem(level(TILE, CELL, 100), numbered))
            .contains("The number must be between 1 and 99.");
        assertThat(tab.findLevelProblem(level(TILE, CELL, 5), numbered))
            .contains("Number 5 is already used on this map.");
        assertThat(tab.findLevelProblem(level(TILE, CELL, 99), numbered)).isEmpty();
        assertThat(tab.findLevelProblem(level(NPC, CELL, 0), plain)).isEmpty();
        assertThat(tab.findLevelProblem(level(NPC, CELL, 2), plain))
            .contains("Only a numbered level tile has a number.");
    }

    @Test
    @DisplayName("A Level keeps its own number when it is changed, and the next free number skips the used ones")
    void numbersAreUniquePerMap() {
        // Prepare
        final Level five = level(TILE, of(1, 1), 5);
        tab.putLevel(level(TILE, of(0, 0), 1));
        tab.putLevel(five);

        // Execute & Verify
        assertThat(tab.findLevelProblem(five, new LevelSpot(TILE, of(1, 1), true))).isEmpty();
        assertThat(tab.nextFreeNumber()).isEqualTo(2);
    }

    @Test
    @DisplayName("Erasing a level tile asks first; OK removes the tile and the Level")
    void erasingALevelTileDeletesItsLevel() {
        // Prepare
        final Level level = levelOnTile();
        when(levelEditing.confirmAndDelete(tab, List.of(level))).thenReturn(true);

        // Execute
        tab.eraseAt(CELL, PIXEL_IN_CELL);

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()]).isSameAs(NULL_TILE);
        assertThat(tab.getLevels()).isEmpty();
    }

    @Test
    @DisplayName("A declined erase keeps the tile and the Level, and is not asked again until the next press")
    void aDeclinedEraseKeepsBoth() {
        // Prepare
        final Level level = levelOnTile();
        when(levelEditing.confirmAndDelete(tab, List.of(level))).thenReturn(false);

        // Execute
        tab.beginGesture();
        tab.eraseAt(CELL, PIXEL_IN_CELL);
        tab.eraseAt(CELL, PIXEL_IN_CELL);
        tab.beginGesture();
        tab.eraseAt(CELL, PIXEL_IN_CELL);

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()]).isSameAs(levelTile);
        assertThat(tab.getLevels()).containsExactly(level);
        verify(levelEditing, times(2)).confirmAndDelete(tab, List.of(level));
    }

    @Test
    @DisplayName("Painting another tile over a level tile asks first; painting the same tile does not")
    void paintingOverALevelTileAsks() {
        // Prepare
        final Level level = levelOnTile();
        final Tile path = Tile.builder().id(2003).type(MAP_PATH).build();
        when(paletteSelectionService.getSelectedTile()).thenReturn(levelTile);

        // Execute
        tab.paintAt(CELL);
        when(paletteSelectionService.getSelectedTile()).thenReturn(path);
        when(levelEditing.confirmAndDelete(tab, List.of(level))).thenReturn(true);
        tab.paintAt(CELL);

        // Verify
        verify(levelEditing, times(1)).confirmAndDelete(any(), any());
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()]).isSameAs(path);
        assertThat(tab.getLevels()).isEmpty();
    }

    @Test
    @DisplayName("A tile without a Level is erased without asking")
    void aTileWithoutALevelIsErased() {
        // Prepare
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()] = levelTile;
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute
        tab.eraseAt(CELL, PIXEL_IN_CELL);

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()]).isSameAs(NULL_TILE);
        verify(levelEditing, never()).confirmAndDelete(any(), any());
    }

    @Test
    @DisplayName("Removing an NPC with a Level asks first; OK removes both, Cancel keeps both")
    void removingAnNpcWithALevelAsks() {
        // Prepare
        placeNpc();
        final Level level = level(NPC, CELL, 0);
        tab.putLevel(level);
        when(levelEditing.confirmAndDelete(tab, List.of(level))).thenReturn(false, true);

        // Execute
        tab.beginGesture();
        tab.eraseAt(CELL, PIXEL_IN_CELL);
        final int kept = tab.findEnemyPlacements().size();
        tab.beginGesture();
        tab.eraseAt(CELL, PIXEL_IN_CELL);

        // Verify
        assertThat(kept).as("Cancel keeps the NPC").isEqualTo(1);
        assertThat(tab.findEnemyPlacements()).isEmpty();
        assertThat(tab.getLevels()).isEmpty();
    }

    @Test
    @DisplayName("Moving an NPC with the arrow keys takes its Level along")
    void aLevelFollowsItsNpc() {
        // Prepare
        placeNpc();
        final Level level = level(NPC, CELL, 0);
        tab.putLevel(level);

        // Execute
        final boolean moved = tab.nudgeSelectedEnemy(TILE_SPRITE_SIZE, 0);

        // Verify
        assertThat(moved).isTrue();
        assertThat(level.getCell()).isEqualTo(of(4, 2));
    }

    @Test
    @DisplayName("Set Size moves the Levels with their cells, and the shrink refusal lists them")
    void levelsFollowTheResize() {
        // Prepare
        final Level level = level(TILE, of(70, 2), 1);
        tab.newMap(80, 10);
        tab.putLevel(level);

        // Execute
        final Map<String, List<Coordinates>> cut = tab.findContentCutBy(64, 10);
        tab.resizeGrid(80, 12);

        // Verify
        assertThat(cut).containsEntry("Levels", List.of(of(70, 2)));
        assertThat(level.getCell()).isEqualTo(of(70, 4));
    }

    @Test
    @DisplayName("Clear Map drops the Levels, and a new map has none")
    void clearMapDropsTheLevels() {
        // Prepare
        tab.putLevel(level(TILE, CELL, 1));

        // Execute
        tab.clearMap();

        // Verify
        assertThat(tab.getLevels()).isEmpty();
    }

    @Test
    @DisplayName("The status bar names the Level under the pointer, or a missing scene")
    void theStatusNamesTheLevel() {
        // Prepare
        tab.putLevel(level(TILE, CELL, 4));
        tab.putLevel(level(NPC, CELL, 0).toBuilder().levelSceneId("gone").build());

        // Execute
        final String note = tab.levelNote(CELL);

        // Verify
        assertThat(note).isEqualTo("  |  Level 4: World 1-1  |  Level: (missing scene)");
        assertThat(tab.levelNote(of(0, 0))).isEmpty();
    }

    @Test
    @DisplayName("A Level has an anchor only while its tile or NPC is on its cell")
    void anchorsAreChecked() {
        // Prepare
        final Level onTile = levelOnTile();
        final Level onNpc = level(NPC, of(5, 5), 0);

        // Execute & Verify
        assertThat(tab.hasAnchor(onTile)).isTrue();
        assertThat(tab.hasAnchor(onNpc)).isFalse();
    }

    private Level levelOnTile() {
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[CELL.y()][CELL.x()] = levelTile;
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        final Level level = level(TILE, CELL, 1);
        tab.putLevel(level);
        return level;
    }

    private void placeNpc() {
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(hammerBro);
        tab.setActiveLayerType(ACTIVE_MAP_OBJECTS);
        tab.placeArmedEnemyAt(CELL);
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(null);
    }

    private Level level(final LevelAnchor anchor, final Coordinates cell, final int number) {
        return Level.builder()
            .worldMapId("world-1")
            .anchor(anchor)
            .cell(cell)
            .number(number)
            .levelSceneId("scene-1")
            .build();
    }
}
