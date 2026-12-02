package house.x1337.app.smb3.ui.editor.pane;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.ui.editor.level.palette.LayerGatedToggleButton;
import house.x1337.app.smb3.ui.editor.level.pane.LevelScenePalettesPane;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.GameEngineTesterTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.map.pane.WorldMapPalettesPane;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * The left side of the editor follows the active tab: the palettes pane for its kind, or nothing. Showing another
 * pane disarms the armed palette item. Stand-in panes and tabs drive a real tab system here; the real panes'
 * choice of tab is checked at the end.
 */
class EditorContentPaneTest {
    private final EditorTabSystem editorTabSystem = new EditorTabSystem();
    private final PaletteSelectionService paletteSelectionService = new PaletteSelectionService();
    private final PalettesPane scenePalettes = new StandInPalettes(SceneTab.class);
    private final PalettesPane mapPalettes = new StandInPalettes(MapTab.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private EditorContentPane contentPane;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(EditorTabSystem.class)).thenReturn(editorTabSystem);
        contentPane = new EditorContentPane(
            List.of(scenePalettes, mapPalettes),
            new MiddlePane(editorTabSystem),
            editorTabSystem,
            paletteSelectionService
        );
        contentPane.init();
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Without a tab no palettes show, and the left side and the divider are hidden")
    void noTabNoPalettes() {
        // Execute & Verify
        assertThat(contentPane.getShownPalettes()).isEmpty();
        assertThat(contentPane.getLeftComponent().isVisible()).isFalse();
        assertThat(contentPane.getDividerSize()).isZero();
    }

    @Test
    @DisplayName("Each kind of tab shows its own palettes as soon as it becomes active")
    void thePalettesFollowTheActiveTab() {
        // Prepare
        final SceneTab scene = new SceneTab();
        final MapTab map = new MapTab();

        // Execute & Verify
        editorTabSystem.addTab(scene);
        assertThat(contentPane.getShownPalettes()).containsSame(scenePalettes);
        assertThat(contentPane.getDividerSize()).isPositive();

        editorTabSystem.addTab(map);
        assertThat(contentPane.getShownPalettes()).containsSame(mapPalettes);

        editorTabSystem.select(scene);
        assertThat(contentPane.getShownPalettes()).containsSame(scenePalettes);
    }

    @Test
    @DisplayName("A tab no palettes apply to, like the tester, hides them, and so does closing the last tab")
    void otherTabsAndNoTabHideThePalettes() {
        // Prepare
        final SceneTab scene = new SceneTab();
        editorTabSystem.addTab(scene);

        // Execute & Verify
        editorTabSystem.addTab(new OtherTab());
        assertThat(contentPane.getShownPalettes()).isEmpty();
        assertThat(contentPane.getDividerSize()).isZero();

        editorTabSystem.select(scene);
        assertThat(contentPane.getShownPalettes()).containsSame(scenePalettes);

        editorTabSystem.removeAll();
        assertThat(contentPane.getShownPalettes()).isEmpty();
    }

    @Test
    @DisplayName("Switching to other palettes disarms the armed item")
    void switchingPalettesDisarms() {
        // Prepare
        editorTabSystem.addTab(new SceneTab());
        final LayerGatedToggleButton armed = mock(LayerGatedToggleButton.class);
        paletteSelectionService.select(armed);

        // Execute
        editorTabSystem.addTab(new MapTab());

        // Verify
        assertThat(paletteSelectionService.hasSelection()).isFalse();
    }

    @Test
    @DisplayName("Switching between two tabs of the same kind keeps the palettes and the armed item")
    void sameKindKeepsTheSelection() {
        // Prepare
        final SceneTab first = new SceneTab();
        editorTabSystem.addTab(first);
        editorTabSystem.addTab(new SceneTab());
        final LayerGatedToggleButton armed = mock(LayerGatedToggleButton.class);
        paletteSelectionService.select(armed);

        // Execute
        editorTabSystem.select(first);

        // Verify
        assertThat(contentPane.getShownPalettes()).containsSame(scenePalettes);
        assertThat(paletteSelectionService.getSelectedButton()).isSameAs(armed);
    }

    @Test
    @DisplayName("Level scene palettes are for level scene tabs, world map ones for map tabs, none for the tester")
    void theRealPanesPickTheirTabs() {
        // Prepare
        final PalettesPane levelScene = mock(LevelScenePalettesPane.class, CALLS_REAL_METHODS);
        final PalettesPane worldMap = mock(WorldMapPalettesPane.class, CALLS_REAL_METHODS);
        final BaseEditorTab levelSceneTab = mock(LevelSceneEditorTab.class);
        final BaseEditorTab worldMapTab = mock(WorldMapEditorTab.class);
        final BaseEditorTab testerTab = mock(GameEngineTesterTab.class);

        // Execute & Verify
        assertThat(levelScene.appliesTo(levelSceneTab)).isTrue();
        assertThat(levelScene.appliesTo(worldMapTab)).isFalse();
        assertThat(levelScene.appliesTo(testerTab)).isFalse();
        assertThat(worldMap.appliesTo(worldMapTab)).isTrue();
        assertThat(worldMap.appliesTo(levelSceneTab)).isFalse();
        assertThat(worldMap.appliesTo(testerTab)).isFalse();
    }

    private static final class StandInPalettes extends PalettesPane {
        private final Class<? extends BaseEditorTab> tabKind;

        private StandInPalettes(final Class<? extends BaseEditorTab> tabKind) {
            this.tabKind = tabKind;
        }

        @Override
        public boolean appliesTo(final BaseEditorTab activeTab) {
            return tabKind.isInstance(activeTab);
        }
    }

    private static class StandInTab extends BaseEditorTab {
        @Override
        public String resolveTitle() {
            return getClass().getSimpleName();
        }
    }

    private static final class SceneTab extends StandInTab {
    }

    private static final class MapTab extends StandInTab {
    }

    private static final class OtherTab extends StandInTab {
    }
}
