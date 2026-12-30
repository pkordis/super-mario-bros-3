package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.EnemyRepository;
import house.x1337.app.smb3.repository.ObjectStampRepository;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.virtualobject.PlatformBehaviourPrompt;
import house.x1337.app.smb3.util.factory.LevelSceneImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.BRICK_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_FREE_FALL;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.WOODEN_PLATFORM_BEHAVIOUR;
import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.DRIFT_LEFT_FALL_ONCE_STOOD_ON;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Wooden platforms on the editor grid, and the behaviour virtual object given to them. The scene is 10 columns by 6
 * rows. The platform stamp is 1x3, anchored on its middle part, so placed on cell (4, 2) it covers cells (3, 2) to
 * (5, 2).
 */
class LevelSceneEditorTabWoodenPlatformTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 10;
    private static final MultiTileArea PLATFORM_CELLS = new MultiTileArea(3, 2, 3, 1);

    private final ObjectStamp platform = ObjectStamp
        .builder()
        .id("platform")
        .objectType(WOODEN_PLATFORM_FREE_FALL)
        .tiles(new Tile[][] {{tile(41), tile(42), tile(43)}})
        .renderingStarter(of(1, 0))
        .build();
    private final EnemyStamp goomba = EnemyStamp
        .builder()
        .id("goomba")
        .enemyType(GOOMBA_NORMAL)
        .tiles(new Tile[][] {{tile(31)}})
        .renderingStarter(of(0, 0))
        .build();
    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private final PlatformBehaviourPrompt prompt = mock(PlatformBehaviourPrompt.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private LevelSceneEditorGrid grid;
    private LevelSceneEditorTab tab;
    private LevelSceneLayer npcLayer;

    @BeforeEach
    void prepare() {
        grid = mock(LevelSceneEditorGrid.class);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(LevelSceneEditorGrid.class), any(), any(), any()))
            .thenReturn(grid);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelObjectService.class))
            .thenReturn(mock(LevelObjectService.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PlatformBehaviourPrompt.class))
            .thenReturn(prompt);
        final EnemyStampService enemyStampService = new EnemyStampService(
            mock(EnemyRepository.class),
            mock(TileService.class)
        );
        enemyStampService.upsert(goomba);
        final ObjectStampService objectStampService = new ObjectStampService(
            mock(ObjectStampRepository.class),
            mock(TileService.class)
        );
        objectStampService.upsert(platform);
        tab = new LevelSceneEditorTab(
            mock(LevelSceneImportRouter.class),
            mock(TilePalettePanel.class),
            paletteSelectionService,
            enemyStampService,
            objectStampService
        );
        tab.setLevelSceneDimensions(new LevelSceneDimensions(COLUMNS, ROWS));
        final List<LevelSceneLayer> layers = new ArrayList<>();
        for (final LevelSceneLayerType type : List.of(AIR, STATIC_ENVIRONMENT, NON_PLAYABLE_CHARACTERS)) {
            layers.add(LevelSceneLayer.builder().type(type).visible(true).tiles(empty()).build());
        }
        npcLayer = layers.getLast();
        tab.setLayers(layers);
        tab.setActiveLayer(npcLayer);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A platform goes on the clicked cell by its rendering starter, is selected and writes no tiles")
    void placingAPlatformAddsAPlacement() {
        // Prepare
        armPlatform();

        // Execute
        tab.paintTile(of(4, 2));

        // Verify
        final ObjectPlacement placed = new ObjectPlacement("platform", 4, 2, null);
        assertThat(npcLayer.getObjectPlacements()).containsExactly(placed);
        assertThat(tab.getSelectedObjectPlacement()).isEqualTo(placed);
        assertThat(Arrays.stream(npcLayer.getTiles()).flatMap(Arrays::stream).toList()).containsOnly(NULL_TILE);
        verify(grid).notePlacement(PLATFORM_CELLS.toPixelArea());
    }

    @Test
    @DisplayName("A platform is refused where its box would leave the scene")
    void aPlatformDoesNotLeaveTheScene() {
        // Prepare
        armPlatform();

        // Execute
        tab.paintTile(of(0, 2));
        tab.paintTile(of(9, 2));

        // Verify
        assertThat(npcLayer.getObjectPlacements()).isEmpty();
    }

    @Test
    @DisplayName("A platform over an enemy's rendering starter is refused, and the enemy blinks")
    void aPlatformOverAnEnemyIsRefused() {
        // Prepare
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(goomba);
        tab.paintTile(of(5, 2));
        armPlatform();

        // Execute
        tab.paintTile(of(4, 2));

        // Verify
        assertThat(npcLayer.getObjectPlacements()).isEmpty();
        verify(grid).refusePlacement(List.of(new MultiTileArea(of(5, 2)).toPixelArea()));
    }

    @Test
    @DisplayName("An enemy over any cell of a platform is refused, and the whole platform blinks")
    void anEnemyOverAPlatformIsRefused() {
        // Prepare
        armPlatform();
        tab.paintTile(of(4, 2));
        when(paletteSelectionService.getSelectedObject()).thenReturn(null);
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(goomba);

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        assertThat(npcLayer.getEnemyPlacements()).isEmpty();
        verify(grid).refusePlacement(List.of(PLATFORM_CELLS.toPixelArea()));
    }

    @Test
    @DisplayName("A behaviour placed exactly over a platform opens the modal and gives the platform what was picked")
    void aBehaviourExactlyOverAPlatformIsGiven() {
        // Prepare
        placePlatform();
        armBehaviour();
        when(prompt.ask(tab, null)).thenReturn(Optional.of(DRIFT_LEFT_FALL_ONCE_STOOD_ON));

        // Execute - the behaviour's lower-left cell on the platform's left cell
        tab.paintTile(of(3, 2));

        // Verify
        assertThat(npcLayer.getObjectPlacements())
            .containsExactly(new ObjectPlacement("platform", 4, 2, DRIFT_LEFT_FALL_ONCE_STOOD_ON));
        verify(grid, never()).refusePlacement(any());
    }

    @Test
    @DisplayName("A behaviour not exactly over a platform is refused: its box blinks and no modal opens")
    void aBehaviourOffAPlatformIsRefused() {
        // Prepare
        placePlatform();
        armBehaviour();

        // Execute - one cell to the right of the platform
        tab.paintTile(of(4, 2));

        // Verify
        verify(grid).refusePlacement(List.of(new MultiTileArea(4, 2, 3, 1).toPixelArea()));
        verify(prompt, never()).ask(any(), any());
        assertThat(npcLayer.getObjectPlacements()).containsExactly(new ObjectPlacement("platform", 4, 2, null));
    }

    @Test
    @DisplayName("A behaviour is only for a wooden platform: over another object of the same size it is refused")
    void aBehaviourIsOnlyForWoodenPlatforms() {
        // Prepare
        final ObjectStamp bricks = ObjectStamp
            .builder()
            .id("bricks")
            .objectType(BRICK_BLOCK)
            .tiles(new Tile[][] {{tile(51), tile(52), tile(53)}})
            .renderingStarter(of(0, 0))
            .build();
        tab.getObjectStampService().upsert(bricks);
        when(paletteSelectionService.getSelectedObject()).thenReturn(bricks);
        tab.paintTile(of(3, 2));
        armBehaviour();

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        verify(grid).refusePlacement(List.of(PLATFORM_CELLS.toPixelArea()));
        verify(prompt, never()).ask(any(), any());
    }

    @Test
    @DisplayName("Placing a behaviour again reopens the modal with the current one, and cancelling keeps it")
    void placingABehaviourAgainReopensTheModal() {
        // Prepare
        placePlatform();
        armBehaviour();
        when(prompt.ask(tab, null)).thenReturn(Optional.of(DRIFT_LEFT_FALL_ONCE_STOOD_ON));
        tab.paintTile(of(3, 2));
        when(prompt.ask(tab, DRIFT_LEFT_FALL_ONCE_STOOD_ON)).thenReturn(Optional.empty());

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        verify(prompt).ask(tab, DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        assertThat(npcLayer.getObjectPlacements().getFirst().behaviour()).isEqualTo(DRIFT_LEFT_FALL_ONCE_STOOD_ON);
    }

    @Test
    @DisplayName("A right click on a platform takes its behaviour off first, then removes the platform")
    void rightClickRemovesTheBehaviourThenThePlatform() {
        // Prepare
        placePlatform();
        npcLayer.getObjectPlacements().set(0, new ObjectPlacement("platform", 4, 2, DRIFT_LEFT_FALL_ONCE_STOOD_ON));

        // Execute & Verify
        tab.eraseAt(of(5, 2), of(85, 40));
        assertThat(npcLayer.getObjectPlacements()).containsExactly(new ObjectPlacement("platform", 4, 2, null));
        tab.eraseAt(of(5, 2), of(85, 40));
        assertThat(npcLayer.getObjectPlacements()).isEmpty();
    }

    @Test
    @DisplayName("Moving the selected platform by a cell takes its behaviour off")
    void nudgingAPlatformDropsItsBehaviour() {
        // Prepare
        placePlatform();
        final ObjectPlacement withBehaviour = new ObjectPlacement("platform", 4, 2, DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        npcLayer.getObjectPlacements().set(0, withBehaviour);
        tab.setSelectedObjectPlacement(withBehaviour);

        // Execute
        final boolean moved = tab.nudgeSelectedObject(1, 0);

        // Verify
        assertThat(moved).isTrue();
        assertThat(npcLayer.getObjectPlacements()).containsExactly(new ObjectPlacement("platform", 5, 2, null));
    }

    @Test
    @DisplayName("A resize moves a platform down with the rows added on top, keeping its behaviour")
    void aResizeMovesThePlatform() {
        // Prepare
        placePlatform();
        npcLayer.getObjectPlacements().set(0, new ObjectPlacement("platform", 4, 2, DRIFT_LEFT_FALL_ONCE_STOOD_ON));

        // Execute
        tab.resizeGrid(COLUMNS, ROWS + 2);

        // Verify
        assertThat(npcLayer.getObjectPlacements())
            .containsExactly(new ObjectPlacement("platform", 4, 4, DRIFT_LEFT_FALL_ONCE_STOOD_ON));
    }

    @Test
    @DisplayName("A resize cutting the columns a platform covers reports them and drops the platform")
    void aResizeCuttingAPlatformDropsIt() {
        // Prepare
        placePlatform();

        // Execute
        final List<Coordinates> cut = tab.findContentCutBy(5, ROWS).get(NON_PLAYABLE_CHARACTERS.getLabel());
        tab.resizeGrid(5, ROWS);

        // Verify
        assertThat(cut).containsExactly(of(5, 2));
        assertThat(npcLayer.getObjectPlacements()).isEmpty();
    }

    @Test
    @DisplayName("The platform behaviour virtual object is three tiles wide, one high and orange")
    void theBehaviourVirtualObjectIsAPlatformsSize() {
        // Execute & Verify
        assertThat(WOODEN_PLATFORM_BEHAVIOUR.getColumns()).isEqualTo(3);
        assertThat(WOODEN_PLATFORM_BEHAVIOUR.getRows()).isEqualTo(1);
        assertThat(WOODEN_PLATFORM_BEHAVIOUR.getColour()).isEqualTo(Color.ORANGE);
    }

    private void placePlatform() {
        armPlatform();
        tab.paintTile(of(4, 2));
        when(paletteSelectionService.getSelectedObject()).thenReturn(null);
    }

    private void armPlatform() {
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(null);
        when(paletteSelectionService.getSelectedObject()).thenReturn(platform);
    }

    private void armBehaviour() {
        when(paletteSelectionService.getSelectedObject()).thenReturn(null);
        when(paletteSelectionService.getSelectedVirtualObject()).thenReturn(WOODEN_PLATFORM_BEHAVIOUR);
    }

    private Tile tile(final int id) {
        return Tile.builder().id(id).type(ENEMY_PART).build();
    }

    private Tile[][] empty() {
        final Tile[][] tiles = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }
}
