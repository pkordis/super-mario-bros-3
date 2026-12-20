package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.VirtualObjectCategory;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.virtualobject.palette.VirtualObjectButton;
import house.x1337.app.smb3.util.factory.LevelSceneImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.VIEWPORT_TOP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.Color.CYAN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/** Placing, moving and removing the scene's optional viewport top from the Virtual Objects palette. */
class ViewportTopPlacementTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 8;

    private final Map<LevelSceneLayerType, LevelSceneLayer> layers = new EnumMap<>(LevelSceneLayerType.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private PaletteSelectionService paletteSelectionService;
    private LevelSceneEditorTab tab;

    @BeforeEach
    void prepare() {
        paletteSelectionService = new PaletteSelectionService();
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(LevelSceneEditorGrid.class), any(), any(), any()))
            .thenReturn(mock(LevelSceneEditorGrid.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(VirtualObjectButton.class))
            .thenAnswer(invocation -> new VirtualObjectButton());

        tab = new LevelSceneEditorTab(
            mock(LevelSceneImportRouter.class),
            mock(TilePalettePanel.class),
            paletteSelectionService,
            mock(EnemyStampService.class),
            mock(ObjectStampService.class)
        );
        tab.setLevelSceneDimensions(new LevelSceneDimensions(COLUMNS, ROWS));
        final List<LevelSceneLayer> ordered = new ArrayList<>();
        for (final LevelSceneLayerType type : List.of(AIR, NON_PLAYABLE_CHARACTERS)) {
            final LevelSceneLayer layer = LevelSceneLayer.builder().type(type).visible(true).tiles(empty()).build();
            layers.put(type, layer);
            ordered.add(layer);
        }
        tab.setLayers(ordered);
        tab.setActiveLayer(layers.get(NON_PLAYABLE_CHARACTERS));
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The viewport top is one cyan tile")
    void itsShapeAndColour() {
        // Execute & Verify
        assertThat(VIEWPORT_TOP.getCategory()).isEqualTo(VirtualObjectCategory.VIEWPORT_TOP);
        assertThat(VIEWPORT_TOP.getColour()).isEqualTo(CYAN);
        assertThat(VIEWPORT_TOP.getRows()).isEqualTo(1);
        assertThat(VIEWPORT_TOP.getColumns()).isEqualTo(1);
        assertThat(VIEWPORT_TOP.getLabel()).isEqualTo("Viewport Top");
    }

    @Test
    @DisplayName("A click puts the viewport top on that cell, and another click moves it")
    void clickPlacesAndMovesIt() {
        // Prepare
        arm(VIEWPORT_TOP);

        // Execute
        tab.paintTile(of(5, 2));
        tab.paintTile(of(1, 3));

        // Verify
        assertThat(tab.getViewportTop()).isEqualTo(of(1, 3));
        assertThat(layers.get(NON_PLAYABLE_CHARACTERS).getTiles()[3][1]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("Nothing is placed while another layer is active")
    void refusedOffTheNpcLayer() {
        // Prepare
        tab.setActiveLayer(layers.get(AIR));
        arm(VIEWPORT_TOP);

        // Execute
        tab.paintTile(of(5, 2));

        // Verify
        assertThat(tab.getViewportTop()).isNull();
    }

    @Test
    @DisplayName("Right-clicking its cell removes it; another cell leaves it in place")
    void rightClickRemovesIt() {
        // Prepare
        arm(VIEWPORT_TOP);
        tab.paintTile(of(2, 2));

        // Execute
        tab.eraseTile(of(3, 2));

        // Verify
        assertThat(tab.getViewportTop()).isEqualTo(of(2, 2));

        // Execute
        tab.eraseTile(of(2, 2));

        // Verify
        assertThat(tab.getViewportTop()).isNull();
    }

    @Test
    @DisplayName("Clearing the scene removes it, and a resize moves it with the ground")
    void clearAndResize() {
        // Prepare
        arm(VIEWPORT_TOP);
        tab.paintTile(of(2, 2));

        // Execute
        tab.resizeGrid(COLUMNS, ROWS + 2);

        // Verify
        assertThat(tab.getViewportTop()).isEqualTo(of(2, 4));
        assertThat(tab.findContentCutBy(COLUMNS, 3)).containsKey(VIEWPORT_TOP.getLabel());

        // Execute
        tab.clearScene();

        // Verify
        assertThat(tab.getViewportTop()).isNull();
    }

    private void arm(final VirtualObjectType type) {
        paletteSelectionService.select(VirtualObjectButton.fromType(type));
    }

    private Tile[][] empty() {
        final Tile[][] tiles = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }
}
