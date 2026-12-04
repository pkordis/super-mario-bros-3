package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.converter.WorldMapConverter;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LOCK_GATE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A world map NPC is placed on the cell, on the Active Map Objects layer only, never over another NPC; it is selected,
 * moved a cell at a time and removed with a right click, and it is saved and loaded with the map.
 */
class WorldMapEditorTabNpcTest {
    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final EnemyStamp hammerBro = EnemyStamp.builder()
        .id("hammer")
        .enemyType(HAMMER_BRO)
        .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).context(WORLD_MAP).build()}})
        .renderingStarter(of(0, 0))
        .build();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EnemyStampService.class))
            .thenReturn(enemyStampService);
        when(enemyStampService.findById(anyString())).thenReturn(Optional.empty());
        when(enemyStampService.findById("hammer")).thenReturn(Optional.of(hammerBro));
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(hammerBro);
        tab = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
        tab.setActiveLayerType(ACTIVE_MAP_OBJECTS);
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("An armed NPC is placed exactly on the clicked cell of Active Map Objects, and selected")
    void anNpcIsPlacedOnTheCell() {
        // Execute
        final boolean armed = tab.placeArmedEnemyAt(of(3, 2));

        // Verify
        final EnemyPlacement placed = new EnemyPlacement("hammer", 3 * TILE_SPRITE_SIZE, 2 * TILE_SPRITE_SIZE);
        assertThat(armed).isTrue();
        assertThat(tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements()).containsExactly(placed);
        assertThat(tab.getSelectedEnemyPlacement()).isEqualTo(placed);
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getEnemyPlacements()).isEmpty();
    }

    @Test
    @DisplayName("An NPC is not placed off the Active Map Objects layer, nor on it while it is hidden")
    void anNpcGoesOnTheActiveMapObjectsLayerOnly() {
        // Execute
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.placeArmedEnemyAt(of(3, 2));
        tab.setActiveLayerType(ACTIVE_MAP_OBJECTS);
        tab.setLayerVisible(ACTIVE_MAP_OBJECTS, false);
        tab.placeArmedEnemyAt(of(4, 2));

        // Verify
        assertThat(tab.findEnemyPlacements()).isEmpty();
        assertThat(tab.canPlaceSelectedEnemy()).as("No preview on a hidden layer").isFalse();
    }

    @Test
    @DisplayName("An NPC over another one is refused, and one outside the map is not placed")
    void anOverlappingNpcIsRefused() {
        // Prepare
        tab.placeArmedEnemyAt(of(3, 2));

        // Execute
        tab.placeArmedEnemyAt(of(3, 2));
        tab.placeArmedEnemyAt(of(-1, 2));
        tab.placeArmedEnemyAt(of(3, 99));

        // Verify
        assertThat(tab.findEnemyPlacements()).hasSize(1);
    }

    @Test
    @DisplayName("A click on an NPC selects it, the arrow keys move it a cell, and never onto another NPC")
    void anNpcIsSelectedAndNudgedByCell() {
        // Prepare
        tab.placeArmedEnemyAt(of(3, 2));
        tab.placeArmedEnemyAt(of(5, 2));
        tab.selectEnemyAt(of(3 * TILE_SPRITE_SIZE + 8, 2 * TILE_SPRITE_SIZE + 8));

        // Execute
        final boolean moved = tab.nudgeSelectedEnemy(TILE_SPRITE_SIZE, 0);
        final boolean blocked = tab.nudgeSelectedEnemy(TILE_SPRITE_SIZE, 0);

        // Verify
        assertThat(moved).isTrue();
        assertThat(blocked).as("The cell holds the other NPC").isFalse();
        assertThat(tab.getSelectedEnemyPlacement().rendererCell()).isEqualTo(of(4, 2));
        assertThat(tab.getSelectedEnemyPlacement().offsetInCell()).isEqualTo(of(0, 0));
        assertThat(tab.selectedEnemyNote()).contains("col=4 row=2");
    }

    @Test
    @DisplayName("A right click removes the NPC under it and leaves the tile of its cell")
    void aRightClickRemovesTheNpc() {
        // Prepare
        final Tile lock = Tile.builder().id(2010).type(MAP_LOCK_GATE).build();
        tab.getLayer(ACTIVE_MAP_OBJECTS).getTiles()[2][3] = lock;
        tab.placeArmedEnemyAt(of(3, 2));

        // Execute
        tab.eraseAt(of(3, 2), of(3 * TILE_SPRITE_SIZE + 4, 2 * TILE_SPRITE_SIZE + 4));

        // Verify
        assertThat(tab.findEnemyPlacements()).isEmpty();
        assertThat(tab.getSelectedEnemyPlacement()).isNull();
        assertThat(tab.getLayer(ACTIVE_MAP_OBJECTS).getTiles()[2][3]).as("The NPC goes first").isSameAs(lock);
    }

    @Test
    @DisplayName("Clear Map removes the NPCs and the selection")
    void clearMapRemovesTheNpcs() {
        // Prepare
        tab.placeArmedEnemyAt(of(3, 2));

        // Execute
        tab.clearMap();

        // Verify
        assertThat(tab.findEnemyPlacements()).isEmpty();
        assertThat(tab.getSelectedEnemyPlacement()).isNull();
    }

    @Test
    @DisplayName("The NPCs are saved with the map and come back when it is loaded")
    void npcsAreSavedAndLoaded() {
        // Prepare
        tab.placeArmedEnemyAt(of(3, 2));
        tab.placeArmedEnemyAt(of(6, 4));
        final WorldMapConverter converter = new WorldMapConverter() {
            @Override
            public TilesProvider getTilesProvider() {
                return id -> Optional.empty();
            }
        };

        // Execute
        final WorldMapRecord record = converter.toWorldMapRecord(tab.toWorldMap());
        final WorldMap loaded = converter.toWorldMap(record);
        final WorldMapEditorTab other = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
        other.load(loaded);

        // Verify
        assertThat(other.findEnemyPlacements()).containsExactly(
            new EnemyPlacement("hammer", 3 * TILE_SPRITE_SIZE, 2 * TILE_SPRITE_SIZE),
            new EnemyPlacement("hammer", 6 * TILE_SPRITE_SIZE, 4 * TILE_SPRITE_SIZE)
        );
        other.getGrid().dispose();
    }
}
