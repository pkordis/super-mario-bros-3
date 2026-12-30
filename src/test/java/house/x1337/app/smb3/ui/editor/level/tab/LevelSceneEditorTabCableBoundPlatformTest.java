package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MultiTileArea;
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
import house.x1337.app.smb3.util.factory.LevelSceneImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_CABLE_BOUND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.TileType.CABLE;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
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
 * Cable-bound wooden platforms on the editor grid go only over a cable. The scene is 10 columns by 6 rows. The stamp
 * is four tiles by two, anchored on its lower-left part, so placed on cell (3, 3) it covers cells (3, 2) to (6, 3),
 * and its middle cells are columns 4 and 5 of rows 2 and 3.
 */
class LevelSceneEditorTabCableBoundPlatformTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 10;
    private static final MultiTileArea PLATFORM_CELLS = new MultiTileArea(3, 2, 4, 2);

    private final ObjectStamp platform = ObjectStamp
        .builder()
        .id("cable-platform")
        .objectType(WOODEN_PLATFORM_CABLE_BOUND)
        .tiles(new Tile[][] {
            {part(41), part(42), part(42), part(43)},
            {part(44), part(45), part(45), part(46)}
        })
        .renderingStarter(of(0, 1))
        .build();
    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private LevelSceneEditorGrid grid;
    private LevelSceneEditorTab tab;
    private LevelSceneLayer npcLayer;
    private LevelSceneLayer landDecorationsLayer;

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
        final ObjectStampService objectStampService = new ObjectStampService(
            mock(ObjectStampRepository.class),
            mock(TileService.class)
        );
        objectStampService.upsert(platform);
        tab = new LevelSceneEditorTab(
            mock(LevelSceneImportRouter.class),
            mock(TilePalettePanel.class),
            paletteSelectionService,
            new EnemyStampService(mock(EnemyRepository.class), mock(TileService.class)),
            objectStampService
        );
        tab.setLevelSceneDimensions(new LevelSceneDimensions(COLUMNS, ROWS));
        final List<LevelSceneLayer> layers = new ArrayList<>();
        for (final LevelSceneLayerType type : List.of(AIR, DECORATIONS_LAND, NON_PLAYABLE_CHARACTERS)) {
            layers.add(LevelSceneLayer.builder().type(type).visible(true).tiles(empty()).build());
        }
        landDecorationsLayer = layers.get(1);
        npcLayer = layers.getLast();
        tab.setLayers(layers);
        tab.setActiveLayer(npcLayer);
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(null);
        when(paletteSelectionService.getSelectedObject()).thenReturn(platform);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @ParameterizedTest(name = "Cable at ({0}, {1})")
    @CsvSource({"4, 2", "5, 2", "4, 3", "5, 3"})
    @DisplayName("A platform with a cable under any of its middle cells is placed")
    void aPlatformOverACableIsPlaced(final int column, final int row) {
        // Prepare
        cableAt(column, row);

        // Execute
        tab.paintTile(of(3, 3));

        // Verify
        assertThat(npcLayer.getObjectPlacements()).containsExactly(new ObjectPlacement("cable-platform", 3, 3, null));
        verify(grid, never()).refusePlacement(any());
    }

    @ParameterizedTest(name = "Cable at ({0}, {1})")
    @CsvSource({"3, 2", "6, 3", "4, 1", "5, 4"})
    @DisplayName("A platform with a cable only under its outer cells, or beside it, is refused and its box blinks")
    void aPlatformOffACableIsRefused(final int column, final int row) {
        // Prepare
        cableAt(column, row);

        // Execute
        tab.paintTile(of(3, 3));

        // Verify
        assertThat(npcLayer.getObjectPlacements()).isEmpty();
        verify(grid).refusePlacement(List.of(PLATFORM_CELLS.toPixelArea()));
    }

    @Test
    @DisplayName("A cable-bound platform cannot be moved off its cable")
    void aPlatformCannotBeNudgedOffItsCable() {
        // Prepare
        cableAt(5, 3);
        tab.paintTile(of(3, 3));

        // Execute
        final boolean movedOff = tab.nudgeSelectedObject(0, -2);
        final boolean movedAlong = tab.nudgeSelectedObject(1, 0);

        // Verify
        assertThat(movedOff).isFalse();
        assertThat(movedAlong).as("Its middle cells still hold the cable").isTrue();
        assertThat(npcLayer.getObjectPlacements()).containsExactly(new ObjectPlacement("cable-platform", 4, 3, null));
    }

    private void cableAt(final int column, final int row) {
        landDecorationsLayer.getTiles()[row][column] = Tile.builder().id(7).type(CABLE).build();
    }

    private Tile part(final int id) {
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
