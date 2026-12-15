package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.virtualobject.PortalDetails;
import house.x1337.app.smb3.ui.editor.level.virtualobject.PortalPrompt;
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
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.IN_AND_OUT;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.WARP_OVERLAPS_ANOTHER_PORTAL;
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
 * A warp note block's own In warp portal, from its placement to everything that takes the block away, and warp portals
 * placed from the Virtual Objects palette. The window and the warning are stubbed.
 *
 * <p>The scene is 6 rows by 8 columns with no pipe anywhere; the block goes on column 3, row 2.
 */
class WarpNoteBlockPortalTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 8;

    private final Map<LevelSceneLayerType, LevelSceneLayer> layers = new EnumMap<>(LevelSceneLayerType.class);
    private final Tile warpBlock = Tile.builder().id(1200).type(OBJECT_INTERACTIVE_SINGLE).build();
    private final Tile otherWarpBlock = Tile.builder().id(1201).type(OBJECT_INTERACTIVE_SINGLE).build();
    private final Tile questionBlock = Tile.builder().id(1210).type(OBJECT_INTERACTIVE_SINGLE).build();
    private final Tile ground = Tile.builder().id(1300).type(SOLID).build();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private PaletteSelectionService paletteSelectionService;
    private PortalPrompt prompt;
    private LevelSceneEditorTab tab;

    @BeforeEach
    void prepare() {
        paletteSelectionService = mock(PaletteSelectionService.class);
        when(paletteSelectionService.hasSelection()).thenReturn(true);
        prompt = mock(PortalPrompt.class);
        final LevelObjectService levelObjectService = mock(LevelObjectService.class);
        when(levelObjectService.isWarpNoteBlock(warpBlock)).thenReturn(true);
        when(levelObjectService.isWarpNoteBlock(otherWarpBlock)).thenReturn(true);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(LevelSceneEditorGrid.class), any(), any(), any()))
            .thenReturn(mock(LevelSceneEditorGrid.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PortalPrompt.class))
            .thenReturn(prompt);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelObjectService.class))
            .thenReturn(levelObjectService);

        tab = new LevelSceneEditorTab(
            mock(LevelSceneImportRouter.class),
            mock(TilePalettePanel.class),
            paletteSelectionService,
            mock(EnemyStampService.class),
            mock(ObjectStampService.class)
        );
        tab.setLevelSceneDimensions(new LevelSceneDimensions(COLUMNS, ROWS));
        final List<LevelSceneLayer> ordered = new ArrayList<>();
        final List<LevelSceneLayerType> types = List.of(
            AIR,
            STATIC_ENVIRONMENT,
            INTERACTIVE_OBJECTS,
            NON_PLAYABLE_CHARACTERS
        );
        for (final LevelSceneLayerType type : types) {
            final LevelSceneLayer layer = LevelSceneLayer.builder().type(type).visible(true).tiles(empty()).build();
            layers.put(type, layer);
            ordered.add(layer);
        }
        tab.setLayers(ordered);
        tab.setActiveLayer(layers.get(INTERACTIVE_OBJECTS));
        tab.setSceneId("scene-1");
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Placing a warp note block asks for its In portal and places both on the cell")
    void placingTheBlockCreatesItsPortal() {
        // Prepare
        armTile(warpBlock);
        when(prompt.ask(tab, PORTAL_WARP, of(3, 2), List.of(IN)))
            .thenReturn(Optional.of(new PortalDetails(IN, "Up to the coin heaven")));

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        assertThat(interactiveTileAt(3, 2)).isSameAs(warpBlock);
        assertThat(tab.getPortals()).hasSize(1);
        final Portal portal = tab.getPortals().getFirst();
        assertThat(portal.getType()).isEqualTo(IN);
        assertThat(portal.getVirtualObjectType()).isEqualTo(PORTAL_WARP);
        assertThat(portal.getLevelSceneId()).isEqualTo("scene-1");
        assertThat(portal.getCoordinates()).isEqualTo(of(3, 2));
        assertThat(portal.getDescription()).isEqualTo("Up to the coin heaven");
        assertThat(tab.isBlockBound(portal)).isTrue();
    }

    @Test
    @DisplayName("Cancelling the window places neither the block nor its portal")
    void cancellingPlacesNothing() {
        // Prepare
        armTile(warpBlock);
        when(prompt.ask(tab, PORTAL_WARP, of(3, 2), List.of(IN))).thenReturn(Optional.empty());

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        assertThat(interactiveTileAt(3, 2)).isSameAs(NULL_TILE);
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("A warp note block over another portal is refused with a warning, and nothing is asked")
    void refusedOverAnotherPortal() {
        // Prepare
        armTile(warpBlock);
        tab.getPortals().add(freeWarpPortal(OUT, 3, 2));

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        verify(prompt).warn(tab, PORTAL_WARP, WARP_OVERLAPS_ANOTHER_PORTAL);
        verify(prompt, never()).ask(any(), any(), any(), any());
        assertThat(interactiveTileAt(3, 2)).isSameAs(NULL_TILE);
        assertThat(tab.getPortals()).hasSize(1);
    }

    @Test
    @DisplayName("Any other tile is placed without a window")
    void otherTilesOpenNoWindow() {
        // Prepare
        armTile(questionBlock);

        // Execute
        tab.paintTile(of(3, 2));

        // Verify
        assertThat(interactiveTileAt(3, 2)).isSameAs(questionBlock);
        assertThat(tab.getPortals()).isEmpty();
        verify(prompt, never()).ask(any(), any(), any(), any());
    }

    @Test
    @DisplayName("A warp note block armed for the Interactive Objects layer is placed on a press only, never on a drag")
    void anArmedWarpBlockPlacesOnPressOnly() {
        // Prepare
        armTile(warpBlock);

        // Execute & Verify
        assertThat(tab.placesOnPressOnly()).isTrue();
        tab.setActiveLayer(layers.get(STATIC_ENVIRONMENT));
        assertThat(tab.placesOnPressOnly()).as("Another layer places no portal").isFalse();
        tab.setActiveLayer(layers.get(INTERACTIVE_OBJECTS));
        armTile(questionBlock);
        assertThat(tab.placesOnPressOnly()).as("Another tile drags as usual").isFalse();
    }

    @Test
    @DisplayName("Erasing the block removes its portal")
    void erasingTheBlockRemovesItsPortal() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute
        tab.eraseTile(of(3, 2));

        // Verify
        assertThat(interactiveTileAt(3, 2)).isSameAs(NULL_TILE);
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("A right click on the NPC layer leaves the block's portal alone")
    void rightClickOnTheNpcLayerKeepsTheBlocksPortal() {
        // Prepare
        placeBlockWithPortal(3, 2);
        tab.setActiveLayer(layers.get(NON_PLAYABLE_CHARACTERS));

        // Execute
        tab.eraseTile(of(3, 2));

        // Verify
        assertThat(tab.getPortals()).hasSize(1);
        assertThat(interactiveTileAt(3, 2)).isSameAs(warpBlock);
    }

    @Test
    @DisplayName("A warp portal placed from the palette is removed by a right click on the NPC layer")
    void rightClickRemovesAFreeWarpPortal() {
        // Prepare
        tab.getPortals().add(freeWarpPortal(IN_AND_OUT, 5, 4));
        tab.setActiveLayer(layers.get(NON_PLAYABLE_CHARACTERS));

        // Execute
        tab.eraseTile(of(5, 4));

        // Verify
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("Overwriting the block's cell through a layer move removes its portal")
    void overwritingTheBlockRemovesItsPortal() {
        // Prepare
        placeBlockWithPortal(3, 2);
        layers.get(STATIC_ENVIRONMENT).getTiles()[2][3] = questionBlock;

        // Execute
        tab.moveTile(questionBlock, INTERACTIVE_OBJECTS);

        // Verify
        assertThat(interactiveTileAt(3, 2)).isSameAs(questionBlock);
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("Moving the block's tile to another layer removes its portal")
    void movingTheBlockOffItsLayerRemovesItsPortal() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute
        tab.moveTile(warpBlock, STATIC_ENVIRONMENT);

        // Verify
        assertThat(layers.get(STATIC_ENVIRONMENT).getTiles()[2][3]).isSameAs(warpBlock);
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("Moving another tile leaves the block and its portal where they are")
    void movingAnotherTileKeepsThePortal() {
        // Prepare
        placeBlockWithPortal(3, 2);
        layers.get(AIR).getTiles()[0][0] = ground;

        // Execute
        tab.moveTile(ground, STATIC_ENVIRONMENT);

        // Verify
        assertThat(tab.getPortals()).hasSize(1);
        assertThat(tab.getPortals().getFirst().getCoordinates()).isEqualTo(of(3, 2));
    }

    @Test
    @DisplayName("Replacing the block with a tile that is no warp note block removes its portal")
    void replacingTheBlockRemovesItsPortal() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute
        tab.replaceTile(warpBlock, questionBlock);

        // Verify
        assertThat(interactiveTileAt(3, 2)).isSameAs(questionBlock);
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("Replacing the block with another warp note block keeps its portal")
    void replacingWithAnotherWarpBlockKeepsThePortal() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute
        tab.replaceTile(warpBlock, otherWarpBlock);

        // Verify
        assertThat(tab.getPortals()).hasSize(1);
    }

    @Test
    @DisplayName("Clear Level Scene removes the block's portal")
    void clearingTheSceneRemovesThePortal() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute
        tab.clearScene();

        // Verify
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("A resize that cuts the block's cell removes its portal")
    void aResizeCuttingTheBlockRemovesItsPortal() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute - three rows fewer cut rows 0 to 2 at the top
        tab.resizeGrid(COLUMNS, ROWS - 3);

        // Verify
        assertThat(tab.getPortals()).isEmpty();
    }

    @Test
    @DisplayName("A resize that adds rows moves the portal down with its block")
    void aResizeMovesThePortalWithItsBlock() {
        // Prepare
        placeBlockWithPortal(3, 2);

        // Execute
        tab.resizeGrid(COLUMNS, ROWS + 2);

        // Verify
        assertThat(interactiveTileAt(3, 4)).isSameAs(warpBlock);
        assertThat(tab.getPortals()).hasSize(1);
        assertThat(tab.getPortals().getFirst().getCoordinates()).isEqualTo(of(3, 4));
    }

    @Test
    @DisplayName("A warp portal from the palette goes anywhere, with no pipe under it, offered Out or In and Out only")
    void aPaletteWarpPortalGoesAnywhere() {
        // Prepare
        tab.setActiveLayer(layers.get(NON_PLAYABLE_CHARACTERS));
        when(paletteSelectionService.getSelectedVirtualObject()).thenReturn(PORTAL_WARP);
        when(prompt.ask(tab, PORTAL_WARP, of(5, 4), List.of(OUT, IN_AND_OUT)))
            .thenReturn(Optional.of(new PortalDetails(OUT, "Coin heaven exit")));

        // Execute
        tab.paintTile(of(5, 4));

        // Verify
        verify(prompt, never()).warn(any(), any(), any());
        assertThat(tab.getPortals()).hasSize(1);
        final Portal portal = tab.getPortals().getFirst();
        assertThat(portal.getVirtualObjectType()).isEqualTo(PORTAL_WARP);
        assertThat(portal.getType()).isEqualTo(OUT);
        assertThat(portal.getCoordinates()).isEqualTo(of(5, 4));
        assertThat(tab.isBlockBound(portal)).as("Not bound to any block").isFalse();
    }

    private void placeBlockWithPortal(final int column, final int row) {
        armTile(warpBlock);
        when(prompt.ask(tab, PORTAL_WARP, of(column, row), List.of(IN)))
            .thenReturn(Optional.of(new PortalDetails(IN, null)));
        tab.paintTile(of(column, row));
        when(paletteSelectionService.getSelectedTile()).thenReturn(null);
    }

    private void armTile(final Tile tile) {
        when(paletteSelectionService.getSelectedTile()).thenReturn(tile);
    }

    private Tile interactiveTileAt(final int column, final int row) {
        return layers.get(INTERACTIVE_OBJECTS).getTiles()[row][column];
    }

    private Portal freeWarpPortal(final PortalType type, final int column, final int row) {
        return Portal.builder()
            .type(type)
            .virtualObjectType(PORTAL_WARP)
            .coordinates(of(column, row))
            .build();
    }

    private Tile[][] empty() {
        final Tile[][] tiles = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }
}
