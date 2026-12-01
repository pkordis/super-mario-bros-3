package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.map.menu.file.SaveWorldMapMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.file.WorldMapFileMenuContribution;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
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
import static java.awt.event.KeyEvent.VK_N;
import static java.awt.event.KeyEvent.VK_S;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Map &gt; New Map is always there; the layer menus only work while a world map tab is active, and follow it. File
 * offers Save Map only for a world map tab.
 */
class WorldMapMenuTest {
    private final EditorTabSystem editorTabSystem = mock(EditorTabSystem.class);
    private final WorldMapTabs worldMapTabs = new WorldMapTabs(editorTabSystem, mock(WorldMapService.class));
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private NewWorldMapMenuItem newMap;
    private WorldMapActiveLayerMenu activeLayer;
    private WorldMapLayerVisibilityMenu layerVisibility;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(EditorTabSystem.class)).thenReturn(editorTabSystem);
        when(editorTabSystem.getActiveTab(WorldMapEditorTab.class)).thenReturn(Optional.empty());
        newMap = new NewWorldMapMenuItem(worldMapTabs, new WorldMapSizeRules());
        newMap.init();
        activeLayer = new WorldMapActiveLayerMenu(worldMapTabs);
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

        activate(new WorldMapEditorTab(new PaletteSelectionService()));
        assertThat(activeLayer.isEnabled()).isTrue();
        assertThat(layerVisibility.isEnabled()).isTrue();

        activate(null);
        assertThat(activeLayer.isEnabled()).isFalse();
        assertThat(layerVisibility.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("The layer menus change the active tab's active layer and visibility, and show its state")
    void theLayerMenusWorkOnTheActiveTab() {
        // Prepare
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService());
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
        final WorldMapEditorTab tab = new WorldMapEditorTab(new PaletteSelectionService());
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
        final SaveWorldMapMenuItem save = new SaveWorldMapMenuItem(worldMapTabs);
        save.init();
        final WorldMapFileMenuContribution contribution = new WorldMapFileMenuContribution(save);

        // Execute & Verify
        assertThat(contribution.appliesTo(new WorldMapEditorTab(new PaletteSelectionService()))).isTrue();
        assertThat(contribution.appliesTo(mock(LevelSceneEditorTab.class))).isFalse();
        assertThat(contribution.getItems()).containsExactly(save);
        assertThat(save.getText()).isEqualTo("Save Map");
        assertThat(save.getAccelerator()).isEqualTo(KeyStroke.getKeyStroke(VK_S, CTRL_DOWN_MASK));
    }

    private void activate(final WorldMapEditorTab tab) {
        when(editorTabSystem.getActiveTab(WorldMapEditorTab.class)).thenReturn(Optional.ofNullable(tab));
        final ArgumentCaptor<ChangeListener> listeners = ArgumentCaptor.forClass(ChangeListener.class);
        verify(editorTabSystem, atLeastOnce()).addChangeListener(listeners.capture());
        listeners.getAllValues().forEach(listener -> listener.stateChanged(new ChangeEvent(editorTabSystem)));
    }
}
