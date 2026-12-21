package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_FORTRESS;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.LOCK;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A lock NPC is opened by one fortress of the map, or by none. The fortress keeps the lock's cell, which follows the
 * lock when it moves, and is dropped when the lock goes.
 */
class WorldMapEditorTabLockTest {
    private static final Coordinates LOCK_CELL = of(3, 2);

    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final EnemyStamp lock = stampOf("lock", LOCK);
    private final EnemyStamp hammerBro = stampOf("hammer", HAMMER_BRO);
    private final Level fortress = levelAt("fortress", of(1, 1));
    private final Level otherFortress = levelAt("other-fortress", of(5, 1));
    private final Level panel = levelAt("panel", of(6, 1));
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
        when(enemyStampService.findById("lock")).thenReturn(Optional.of(lock));
        when(enemyStampService.findById("hammer")).thenReturn(Optional.of(hammerBro));
        tab = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
        tab.setActiveLayerType(ACTIVE_MAP_OBJECTS);
        put(fortress.getCell(), Tile.builder().id(10).type(MAP_FORTRESS).build());
        put(otherFortress.getCell(), Tile.builder().id(10).type(MAP_FORTRESS).build());
        put(panel.getCell(), Tile.builder().id(11).type(MAP_LEVEL).build());
        tab.setLevels(List.of(fortress, otherFortress, panel));
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(lock);
        tab.placeArmedEnemyAt(LOCK_CELL);
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(hammerBro);
        tab.placeArmedEnemyAt(of(4, 3));
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A lock NPC is found under the pointer, another NPC is not, nor a lock off the NPC layer")
    void findsTheLockUnderThePointer() {
        // Execute
        final Optional<Coordinates> onTheLock = tab.findLockAt(pixelIn(LOCK_CELL));
        final Optional<Coordinates> onTheBrother = tab.findLockAt(pixelIn(of(4, 3)));
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        final Optional<Coordinates> offTheLayer = tab.findLockAt(pixelIn(LOCK_CELL));

        // Verify
        assertThat(onTheLock).contains(LOCK_CELL);
        assertThat(onTheBrother).isEmpty();
        assertThat(offTheLayer).isEmpty();
    }

    @Test
    @DisplayName("A lock is offered the given fortresses of the tab that open no other lock, its own included")
    void theFortressesFreeForALock() {
        // Prepare
        tab.openLockWith(LOCK_CELL, fortress);
        otherFortress.setLockCell(of(8, 8));
        final List<String> fortressIds = List.of(fortress.getId(), otherFortress.getId(), "not-on-the-tab");

        // Execute
        final List<Level> free = tab.findFortressesFreeFor(LOCK_CELL, fortressIds);
        final List<Level> freeForAnother = tab.findFortressesFreeFor(of(0, 0), fortressIds);

        // Verify
        assertThat(free).containsExactly(fortress);
        assertThat(freeForAnother).isEmpty();
    }

    @Test
    @DisplayName("A lock is opened by one fortress at a time, and by none once None is chosen")
    void oneFortressOpensALock() {
        // Execute & Verify
        tab.openLockWith(LOCK_CELL, fortress);
        assertThat(tab.findFortressOpening(LOCK_CELL)).contains(fortress);
        tab.openLockWith(LOCK_CELL, otherFortress);
        assertThat(tab.findFortressOpening(LOCK_CELL)).contains(otherFortress);
        assertThat(fortress.getLockCell()).as("The previous fortress lets go").isNull();
        tab.openLockWith(LOCK_CELL, null);
        assertThat(tab.findFortressOpening(LOCK_CELL)).isEmpty();
        assertThat(otherFortress.getLockCell()).isNull();
    }

    @Test
    @DisplayName("A lock moved with the arrow keys keeps its fortress; a lock removed loses it")
    void theFortressFollowsTheLock() {
        // Prepare
        tab.openLockWith(LOCK_CELL, fortress);
        tab.selectEnemyAt(pixelIn(LOCK_CELL));

        // Execute & Verify
        tab.nudgeSelectedEnemy(0, TILE_SPRITE_SIZE);
        assertThat(fortress.getLockCell()).isEqualTo(of(3, 3));
        tab.eraseAt(of(3, 3), pixelIn(of(3, 3)));
        assertThat(tab.findEnemyPlacements()).as("The brother is left").hasSize(1);
        assertThat(fortress.getLockCell()).isNull();
    }

    private Coordinates pixelIn(final Coordinates cell) {
        return of(cell.x() * TILE_SPRITE_SIZE + 8, cell.y() * TILE_SPRITE_SIZE + 8);
    }

    private void put(final Coordinates cell, final Tile tile) {
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[cell.y()][cell.x()] = tile;
    }

    private Level levelAt(final String id, final Coordinates cell) {
        return Level.builder().id(id).anchor(TILE).cell(cell).levelSceneId("scene-" + id).build();
    }

    private EnemyStamp stampOf(final String id, final EnemyType type) {
        return EnemyStamp.builder()
            .id(id)
            .enemyType(type)
            .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).context(WORLD_MAP).build()}})
            .renderingStarter(of(0, 0))
            .build();
    }
}
