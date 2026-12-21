package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.config.enumeration.GameEnumHydrator;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.component.ScrollableFlowPanel;
import house.x1337.app.smb3.ui.editor.component.WrapLayout;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileContextMenu;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileReplacementPicker;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileStampCreation;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileWindows;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TileButton;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapActiveLayerMenu;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.lang.reflect.Field;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.BUSH;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The world map Tiles palette holds only world map tiles, greys those the active map layer cannot take, and switches
 * to a tile's map layer when a greyed one is clicked. No world map tile type exists yet, so one test type is made to
 * own the paths layer for the time of a test.
 */
class WorldMapTilePalettePanelTest {
    private static final TileType PATH_TYPE = BUSH;

    private final TileService tileService = mock(TileService.class);
    private final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
    private final WorldMapEditorTab activeTab = mock(WorldMapEditorTab.class);
    private final WorldMapActiveLayerMenu activeLayerMenu = mock(WorldMapActiveLayerMenu.class);
    private final PaletteSelectionService paletteSelectionService = new PaletteSelectionService();
    private final Tile mapTile = tile(2001, WORLD_MAP, PATH_TYPE);
    private final Tile levelTile = tile(1001, LEVEL_SCENE, SOLID);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapTilePalettePanel palette;

    @BeforeEach
    void prepare() throws ReflectiveOperationException {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(ScrollableFlowPanel.class))
            .thenAnswer(invocation -> new ScrollableFlowPanel());
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(WrapLayout.class))
            .thenAnswer(invocation -> new WrapLayout());
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PaletteSelectionService.class))
            .thenReturn(paletteSelectionService);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(WorldMapActiveLayerMenu.class))
            .thenReturn(activeLayerMenu);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(TileButton.class), any()))
            .thenAnswer(invocation -> new TileButton(invocation.getArgument(1)));
        ownWorldMapLayer(PATH_TYPE, PATHS_AND_LEVELS);
        when(worldMapTabs.getActiveTab()).thenReturn(activeTab);
        when(activeTab.getActiveLayerType()).thenReturn(BACKGROUND);
        when(tileService.getClassifiedTiles(WORLD_MAP)).thenReturn(List.of(mapTile));
        palette = new WorldMapTilePalettePanel(
            tileService,
            worldMapTabs,
            paletteSelectionService,
            new TileContextMenu(
                mock(TileWindows.class),
                mock(TileReplacementPicker.class),
                mock(TileStampCreation.class)
            )
        );
        palette.init();
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
        new GameEnumHydrator().hydrate(TileType.class);
    }

    @Test
    @DisplayName("The palette holds the stored world map tiles and turns away level scene ones")
    void onlyWorldMapTiles() {
        // Execute
        palette.addTile(levelTile);
        palette.showTile(levelTile);

        // Verify
        assertThat(palette.getContext()).isEqualTo(WORLD_MAP);
        assertThat(palette.getButtons()).extracting(TileButton::getTile).containsExactly(mapTile);
        assertThat(palette.getButtons()).hasOnlyElementsOfType(WorldMapTileButton.class);
    }

    @Test
    @DisplayName("A map NPC part never shows in the map Tiles palette: NPCs are placed from the NPC palette")
    void mapNpcPartsStayOut() {
        // Execute
        palette.addTile(tile(2003, WORLD_MAP, ENEMY_PART));
        palette.showTile(tile(2004, WORLD_MAP, ENEMY_PART));

        // Verify
        assertThat(palette.getButtons()).extracting(TileButton::getTile).containsExactly(mapTile);
    }

    @Test
    @DisplayName("A tile is greyed while the active map layer cannot take it, and shows again on its own layer")
    void greyedOffItsLayer() {
        // Execute & Verify
        assertThat(onlyButton().isOutOfActiveLayer()).isTrue();
        assertThat(onlyButton().getToolTipText()).contains("Paths and Levels");

        when(activeTab.getActiveLayerType()).thenReturn(PATHS_AND_LEVELS);
        palette.syncEnabledState();
        assertThat(onlyButton().isOutOfActiveLayer()).isFalse();
    }

    @Test
    @DisplayName("Clicking a greyed tile switches the map to the tile's layer and arms it")
    void clickingAGreyedTileSwitchesLayer() {
        // Prepare
        when(activeLayerMenu.activate(PATHS_AND_LEVELS)).thenReturn(true);

        // Execute
        onlyButton().doClick();

        // Verify
        verify(activeLayerMenu).activate(PATHS_AND_LEVELS);
        assertThat(paletteSelectionService.getSelectedTile()).isSameAs(mapTile);
    }

    @Test
    @DisplayName("A tile shown through the palettes lands in the palette of its own context only")
    void eachTileGoesToItsOwnPalette() {
        // Prepare
        when(tileService.getClassifiedTiles(LEVEL_SCENE)).thenReturn(List.of());
        final TilePalettePanel levelScenePalette = new TilePalettePanel(
            tileService,
            mock(LevelSceneTabs.class),
            paletteSelectionService,
            new TileContextMenu(
                mock(TileWindows.class),
                mock(TileReplacementPicker.class),
                mock(TileStampCreation.class)
            )
        );
        levelScenePalette.init();
        final TilePalettes palettes = new TilePalettes(List.of(levelScenePalette, palette));
        final Tile newMapTile = tile(2002, WORLD_MAP, PATH_TYPE);

        // Execute
        palettes.showTile(newMapTile);
        palettes.showTile(levelTile);

        // Verify
        assertThat(palette.getButtons()).extracting(TileButton::getTile).containsExactly(mapTile, newMapTile);
        assertThat(levelScenePalette.getButtons()).extracting(TileButton::getTile).containsExactly(levelTile);
    }

    @Test
    @DisplayName("A world map tile offers Edit on a right click, as a level scene tile does")
    void aWorldMapTileOffersEdit() {
        // Execute
        final JPopupMenu menu = onlyButton().getComponentPopupMenu();

        // Verify
        assertThat(menu).isNotNull();
        assertThat(((JMenuItem) menu.getComponent(0)).getText()).isEqualTo("Edit");
    }

    private TileButton onlyButton() {
        assertThat(palette.getButtons()).hasSize(1);
        return palette.getButtons().getFirst();
    }

    private Tile tile(final int id, final GameContext context, final TileType type) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        return Tile.builder()
            .id(id)
            .type(type)
            .context(context)
            .argbData(pixels)
            .originalArgbData(pixels)
            .build();
    }

    private void ownWorldMapLayer(final TileType type, final WorldMapLayerType layer)
        throws ReflectiveOperationException {
        final Field field = TileType.class.getDeclaredField("worldMapLayerOwningType");
        field.setAccessible(true);
        field.set(type, layer);
    }
}
