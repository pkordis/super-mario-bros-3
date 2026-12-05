package house.x1337.app.smb3.ui.editor.map.toolbar;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.game.map.run.WorldMapNpc;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapStartTileCheck;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Run Map is the Run button's target for a world map tab. It runs the map as the tab holds it from its Start tile,
 * and refuses a map without exactly one Start tile.
 */
class WorldMapTestRunTargetTest {
    private final WorldMapStartTileCheck startTileCheck = mock(WorldMapStartTileCheck.class);
    private final WorldMapEditorTab tab = mock(WorldMapEditorTab.class);
    private final EnemyStamp hammerBro = EnemyStamp.builder().id("hammer").renderingStarter(of(0, 0)).build();
    private final EnemyPlacement placed = new EnemyPlacement("hammer", 48, 16);
    private final EnemyPlacement unknown = new EnemyPlacement("gone", 80, 16);
    private final Level level = Level.builder().anchor(TILE).cell(of(4, 2)).number(1).levelSceneId("s").build();
    private final WorldMap worldMap = WorldMap.builder().dimensions(new WorldMapDimensions(64, 9)).build();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapTestRunTarget target;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(WorldMapRun.class), any(), any()))
            .thenAnswer(invocation -> new WorldMapRun(invocation.getArgument(1), invocation.getArgument(2)));
        target = spy(new WorldMapTestRunTarget(startTileCheck));
        doNothing().when(target).startSession(any());
        when(tab.toWorldMap()).thenReturn(worldMap);
        when(tab.getLevels()).thenReturn(List.of(level));
        when(tab.findStartTileCells()).thenReturn(List.of(of(2, 4)));
        when(tab.getLayer(ACTIVE_MAP_OBJECTS)).thenReturn(
            WorldMapLayer.builder().type(ACTIVE_MAP_OBJECTS).enemyPlacements(List.of(placed, unknown)).build()
        );
        when(tab.findStampOf(placed)).thenReturn(Optional.of(hammerBro));
        when(tab.findStampOf(unknown)).thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("It handles world map tabs only, as Run Map")
    void itHandlesWorldMapTabs() {
        // Execute & Verify
        assertThat(target.handles(tab)).isTrue();
        assertThat(target.handles(mock(LevelSceneEditorTab.class))).isFalse();
        assertThat(target.getLabel()).isEqualTo("Run Map");
    }

    @Test
    @DisplayName("A map that fails the Start tile check does not start")
    void aMapWithoutOneStartTileDoesNotStart() {
        // Prepare
        when(startTileCheck.passes(tab, tab)).thenReturn(false);

        // Execute
        target.run(tab);

        // Verify
        verify(target, never()).startSession(any());
    }

    @Test
    @DisplayName("A map that passes starts from its Start tile, with its Levels and the NPCs whose stamp is stored")
    void aValidMapStartsFromItsStartTile() {
        // Prepare
        when(startTileCheck.passes(tab, tab)).thenReturn(true);
        final ArgumentCaptor<WorldMapRun> run = ArgumentCaptor.forClass(WorldMapRun.class);

        // Execute
        target.run(tab);

        // Verify
        verify(target).startSession(run.capture());
        assertThat(run.getValue().getWorldMap()).isSameAs(worldMap);
        assertThat(run.getValue().getWalk().cell()).isEqualTo(of(2, 4));
        assertThat(run.getValue().getLevels()).containsExactly(level);
        assertThat(run.getValue().getNonPlayableCharacters()).containsExactly(new WorldMapNpc(placed, hammerBro));
        assertThat(run.getValue().isInLevel()).isFalse();
    }
}
