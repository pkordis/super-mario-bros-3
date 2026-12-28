package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.LevelService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.component.GridResizer;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.map.browse.WorldMapCatalog;
import house.x1337.app.smb3.ui.editor.map.level.WorldMapLevelEditing;
import house.x1337.app.smb3.ui.editor.map.menu.file.SaveWorldMapMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.file.SaveWorldMapWindow;
import house.x1337.app.smb3.ui.editor.map.menu.file.WorldMapFileMenuContribution;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapItemPalettePanel;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapNpcPalettePanel;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapTilePalettePanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapStartTileCheck;
import house.x1337.app.smb3.ui.editor.level.tile.edit.ImportedTileChoice;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.map.toolbar.WorldMapTestRunTarget;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import javax.swing.KeyStroke;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static java.awt.event.InputEvent.ALT_DOWN_MASK;
import static java.awt.event.InputEvent.CTRL_DOWN_MASK;
import static java.awt.event.InputEvent.SHIFT_DOWN_MASK;
import static java.awt.event.KeyEvent.VK_C;
import static java.awt.event.KeyEvent.VK_F9;
import static java.awt.event.KeyEvent.VK_I;
import static java.awt.event.KeyEvent.VK_N;
import static java.awt.event.KeyEvent.VK_S;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Map &gt; New Map, Browse Maps and Import from PNG are always there; Clear Map, Set Size and the layer menus only
 * work while a world map tab is active, and follow it. File offers Save Map only for a world map tab.
 */
class WorldMapMenuTest {
    private final EditorTabSystem editorTabSystem = mock(EditorTabSystem.class);
    private final WorldMapTabs worldMapTabs = new WorldMapTabs(
        editorTabSystem,
        mock(WorldMapService.class),
        mock(LevelService.class),
        mock(LevelSceneService.class)
    );
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private NewWorldMapMenuItem newMap;
    private BrowseWorldMapsMenuItem browseMaps;
    private ImportFromPngWorldMapMenuItem importFromPng;
    private ClearWorldMapMenuItem clearMap;
    private SetWorldMapSizeMenuItem setSize;
    private WorldMapActiveLayerMenu activeLayer;
    private WorldMapLayerVisibilityMenu layerVisibility;
    private final WorldMapNpcPalettePanel npcPalette = mock(WorldMapNpcPalettePanel.class);

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(EditorTabSystem.class)).thenReturn(editorTabSystem);
        when(editorTabSystem.getActiveTab(WorldMapEditorTab.class)).thenReturn(Optional.empty());
        newMap = new NewWorldMapMenuItem(worldMapTabs, new WorldMapSizeRules());
        newMap.init();
        browseMaps = new BrowseWorldMapsMenuItem(mock(WorldMapCatalog.class));
        browseMaps.init();
        importFromPng = new ImportFromPngWorldMapMenuItem(
            mock(PngFileImporter.class),
            mock(WorldMapImageImporter.class),
            worldMapTabs,
            mock(ImportedTileChoice.class)
        );
        importFromPng.init();
        clearMap = new ClearWorldMapMenuItem(worldMapTabs, mock(WorldMapLevelEditing.class));
        clearMap.init();
        setSize = new SetWorldMapSizeMenuItem(worldMapTabs, new WorldMapSizeRules(), new GridResizer());
        setSize.init();
        activeLayer = new WorldMapActiveLayerMenu(worldMapTabs, mock(WorldMapTilePalettePanel.class), npcPalette);
        activeLayer.init();
        layerVisibility = new WorldMapLayerVisibilityMenu(worldMapTabs);
        layerVisibility.init();
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("New Map is always enabled, on Ctrl+Alt+N; the layer menus only with a world map tab")
    void enablementFollowsTheActiveTab() {
        // Execute & Verify
        assertThat(newMap.isEnabled()).isTrue();
        assertThat(newMap.getAccelerator()).isEqualTo(KeyStroke.getKeyStroke(VK_N, CTRL_DOWN_MASK | ALT_DOWN_MASK));
        assertThat(activeLayer.isEnabled()).isFalse();
        assertThat(layerVisibility.isEnabled()).isFalse();

        activate(new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter()));
        assertThat(activeLayer.isEnabled()).isTrue();
        assertThat(layerVisibility.isEnabled()).isTrue();

        activate(null);
        assertThat(activeLayer.isEnabled()).isFalse();
        assertThat(layerVisibility.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Browse Maps is always enabled; Clear Map, on Ctrl+Alt+Shift+C, and Set Size only with a map tab")
    void browseClearAndSetSizeEnablement() {
        // Execute & Verify
        assertThat(browseMaps.getText()).isEqualTo("Browse Maps...");
        assertThat(browseMaps.isEnabled()).isTrue();
        assertThat(clearMap.getText()).isEqualTo("Clear Map");
        assertThat(clearMap.getAccelerator())
            .isEqualTo(KeyStroke.getKeyStroke(VK_C, CTRL_DOWN_MASK | ALT_DOWN_MASK | SHIFT_DOWN_MASK));
        assertThat(clearMap.isEnabled()).isFalse();
        assertThat(setSize.getText()).isEqualTo("Set Size...");
        assertThat(setSize.isEnabled()).isFalse();

        activate(new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter()));
        assertThat(browseMaps.isEnabled()).isTrue();
        assertThat(clearMap.isEnabled()).isTrue();
        assertThat(setSize.isEnabled()).isTrue();

        activate(null);
        assertThat(clearMap.isEnabled()).isFalse();
        assertThat(setSize.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Import from PNG is always enabled, on Ctrl+Alt+I")
    void importFromPngIsAlwaysEnabled() {
        // Execute & Verify
        assertThat(importFromPng.getText()).isEqualTo("Import from PNG...");
        assertThat(importFromPng.getAccelerator())
            .isEqualTo(KeyStroke.getKeyStroke(VK_I, CTRL_DOWN_MASK | ALT_DOWN_MASK));
        assertThat(importFromPng.isEnabled()).isTrue();
        activate(new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter()));
        assertThat(importFromPng.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Map holds New, Browse, Import, Clear, Set Size, the layers, NPCs, map objects and Levels, then Test")
    void theMenuOrder() {
        // Prepare
        final CreateWorldMapNpcFromImageMenuItem createNpc = new CreateWorldMapNpcFromImageMenuItem(
            mock(PngFileImporter.class),
            mock(TileService.class)
        );
        createNpc.init();
        final WorldMapNpcsMenu npcs = new WorldMapNpcsMenu(createNpc);
        npcs.init();
        final CreateCustomWorldMapObjectMenuItem createMapObject = new CreateCustomWorldMapObjectMenuItem(
            mock(PngFileImporter.class),
            mock(TileService.class)
        );
        createMapObject.init();
        final WorldMapLevelsMenuItem levels = new WorldMapLevelsMenuItem(
            worldMapTabs,
            mock(WorldMapLevelEditing.class),
            mock(LevelSceneService.class),
            mock(LevelSceneTabs.class)
        );
        levels.init();
        final ImportInventoryItemMenuItem importItem = new ImportInventoryItemMenuItem(
            mock(PngFileImporter.class),
            mock(InventoryItemService.class),
            mock(WorldMapItemPalettePanel.class)
        );
        importItem.init();
        final TestWorldMapMenuItem testWorldMap = new TestWorldMapMenuItem(
            worldMapTabs,
            mock(WorldMapTestRunTarget.class)
        );
        testWorldMap.init();
        final WorldMapMenu menu = new WorldMapMenu(
            newMap,
            browseMaps,
            importFromPng,
            clearMap,
            setSize,
            activeLayer,
            layerVisibility,
            npcs,
            createMapObject,
            importItem,
            levels,
            testWorldMap
        );

        // Execute
        menu.init();

        // Verify
        assertThat(menu.getText()).isEqualTo("Map");
        assertThat(menu.getItemCount()).isEqualTo(16);
        assertThat(menu.getItem(0)).isSameAs(newMap);
        assertThat(menu.getItem(1)).isSameAs(browseMaps);
        assertThat(menu.getItem(2)).isSameAs(importFromPng);
        assertThat(menu.getItem(3)).as("A separator").isNull();
        assertThat(menu.getItem(4)).isSameAs(clearMap);
        assertThat(menu.getItem(5)).isSameAs(setSize);
        assertThat(menu.getItem(6)).as("A separator").isNull();
        assertThat(menu.getItem(7)).isSameAs(activeLayer);
        assertThat(menu.getItem(8)).isSameAs(layerVisibility);
        assertThat(menu.getItem(9)).as("A separator").isNull();
        assertThat(menu.getItem(10)).isSameAs(npcs);
        assertThat(menu.getItem(11)).isSameAs(createMapObject);
        assertThat(menu.getItem(12)).isSameAs(importItem);
        assertThat(importItem.getText()).isEqualTo("Import Item from PNG...");
        assertThat(menu.getItem(13)).isSameAs(levels);
        assertThat(menu.getItem(14)).as("A separator").isNull();
        assertThat(menu.getItem(15)).isSameAs(testWorldMap);
        assertThat(testWorldMap.getText()).isEqualTo("Test World Map");
        assertThat(testWorldMap.getAccelerator())
            .isEqualTo(KeyStroke.getKeyStroke(VK_F9, CTRL_DOWN_MASK | ALT_DOWN_MASK));
        assertThat(testWorldMap.isEnabled()).as("Only with a world map tab").isFalse();
        assertThat(levels.getText()).isEqualTo("Levels...");
        assertThat(levels.isEnabled()).as("Only with a world map tab").isFalse();
        assertThat(npcs.getText()).isEqualTo("NPCs");
        assertThat(npcs.getItemCount()).isEqualTo(1);
        assertThat(npcs.getItem(0)).as("Create from Image...").isSameAs(createNpc);
    }

    @Test
    @DisplayName("The layer menus change the active tab's active layer and visibility, and show its state")
    void theLayerMenusWorkOnTheActiveTab() {
        // Prepare
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        tab.setLayerVisible(DECORATIONS, false);
        activate(tab);

        // Execute
        activeLayer.getItem(PATHS_AND_LEVELS).doClick();
        layerVisibility.getItem(DECORATIONS).doClick();

        // Verify
        assertThat(tab.getActiveLayerType()).isEqualTo(PATHS_AND_LEVELS);
        assertThat(activeLayer.getItem(PATHS_AND_LEVELS).isSelected()).isTrue();
        assertThat(tab.getLayer(DECORATIONS).isVisible()).as("Shown again by the click").isTrue();
    }

    @Test
    @DisplayName("Hidden layers show unticked when their tab becomes active")
    void visibilityIsReadFromTheTab() {
        // Prepare
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        tab.setLayerVisible(DECORATIONS, false);

        // Execute
        activate(tab);

        // Verify
        assertThat(layerVisibility.getItem(DECORATIONS).isSelected()).isFalse();
        assertThat(layerVisibility.getItem(PATHS_AND_LEVELS).isSelected()).isTrue();
    }

    @Test
    @DisplayName("File offers Save Map, on Ctrl+S, for a world map tab only")
    void saveMapIsForWorldMapTabs() {
        // Prepare
        final SaveWorldMapMenuItem save = new SaveWorldMapMenuItem(worldMapTabs, mock(WorldMapStartTileCheck.class));
        save.init();
        final WorldMapFileMenuContribution contribution = new WorldMapFileMenuContribution(save);
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());

        // Execute & Verify
        assertThat(contribution.appliesTo(tab)).isTrue();
        assertThat(contribution.appliesTo(mock(LevelSceneEditorTab.class))).isFalse();
        assertThat(contribution.getItems()).containsExactly(save);
        assertThat(save.getText()).isEqualTo("Save Map");
        assertThat(save.getAccelerator()).isEqualTo(KeyStroke.getKeyStroke(VK_S, CTRL_DOWN_MASK));
    }

    @Test
    @DisplayName("Save Map opens the save window only when the Start tile check passes")
    void saveMapNeedsTheStartTileCheck() {
        // Prepare
        final WorldMapStartTileCheck startTileCheck = mock(WorldMapStartTileCheck.class);
        final SaveWorldMapWindow window = mock(SaveWorldMapWindow.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(eq(SaveWorldMapWindow.class), any(), any()))
            .thenReturn(window);
        final SaveWorldMapMenuItem save = new SaveWorldMapMenuItem(worldMapTabs, startTileCheck);
        save.init();
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        activate(tab);
        when(startTileCheck.passes(any(), eq(tab))).thenReturn(false);

        // Execute
        save.doClick();

        // Verify
        verify(window, never()).setVisible(true);

        // Execute
        when(startTileCheck.passes(any(), eq(tab))).thenReturn(true);
        save.doClick();

        // Verify
        verify(window).setVisible(true);
    }
    @Test
    @DisplayName("Test World Map runs the active map through the Run Map target")
    void testWorldMapRunsTheActiveMap() {
        // Prepare
        final WorldMapTestRunTarget target = mock(WorldMapTestRunTarget.class);
        final TestWorldMapMenuItem testWorldMap = new TestWorldMapMenuItem(worldMapTabs, target);
        testWorldMap.init();
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        activate(tab);

        // Execute
        testWorldMap.doClick();

        // Verify
        assertThat(testWorldMap.isEnabled()).isTrue();
        verify(target).run(tab);
    }

    @Test
    @DisplayName("Clear Map warns that the map's Levels go from the database too")
    void clearMapWarnsAboutLevels() {
        // Prepare
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        final String none = clearMap.confirmation(tab);
        tab.putLevel(Level.builder().anchor(LevelAnchor.TILE).cell(Coordinates.of(1, 1)).number(1).build());
        final String one = clearMap.confirmation(tab);
        tab.putLevel(Level.builder().anchor(LevelAnchor.NPC).cell(Coordinates.of(2, 1)).build());

        // Execute
        final String two = clearMap.confirmation(tab);

        // Verify
        assertThat(none).isEqualTo("Clear all tiles?");
        assertThat(one).isEqualTo("Clear all tiles? This will also delete the map's 1 Level from the database.");
        assertThat(two).isEqualTo("Clear all tiles? This will also delete the map's 2 Levels from the database.");
    }

    private void activate(final WorldMapEditorTab tab) {
        when(editorTabSystem.getActiveTab(WorldMapEditorTab.class)).thenReturn(Optional.ofNullable(tab));
        final ArgumentCaptor<ChangeListener> listeners = ArgumentCaptor.forClass(ChangeListener.class);
        verify(editorTabSystem, atLeastOnce()).addChangeListener(listeners.capture());
        listeners.getAllValues().forEach(listener -> listener.stateChanged(new ChangeEvent(editorTabSystem)));
    }
}
