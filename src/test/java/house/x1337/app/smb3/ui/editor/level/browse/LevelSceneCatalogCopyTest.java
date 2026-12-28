package house.x1337.app.smb3.ui.editor.level.browse;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.menu.file.SaveLevelSceneWindow;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorGrid;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.util.factory.LevelSceneImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static house.x1337.app.smb3.enumeration.LevelType.TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_HORIZONTAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_VERTICAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Copy builds a tab from the stored scene the way Open does, then makes it a new, unsaved scene without portals and
 * opens the Save Scene window on it.
 */
class LevelSceneCatalogCopyTest {
    private final LevelSceneTabs levelSceneTabs = mock(LevelSceneTabs.class);
    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);
    private final LevelSceneCatalog catalog = new LevelSceneCatalog(levelSceneService, levelSceneTabs);
    private final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);
    private final SaveLevelSceneWindow saveWindow = mock(SaveLevelSceneWindow.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        // LevelScene resolves its vibration collaborator in a field initialiser.
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelSceneVibration.class))
            .thenReturn(mock(LevelSceneVibration.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelSceneImportRouter.class))
            .thenReturn(mock(LevelSceneImportRouter.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(TilePalettePanel.class))
            .thenReturn(mock(TilePalettePanel.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PaletteSelectionService.class))
            .thenReturn(mock(PaletteSelectionService.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(LevelSceneEditorTab.class), any(), any(), any(), any(), any()))
            .thenReturn(tab);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(SaveLevelSceneWindow.class), any(), any(), any()))
            .thenReturn(saveWindow);
        when(tab.getLevelSceneEditorGrid()).thenReturn(mock(LevelSceneEditorGrid.class));
        when(tab.getLevelSceneDimensions()).thenReturn(new LevelSceneDimensions(4, 4));
        when(tab.resolveTitle()).thenReturn("World 1-1");
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The copy has no scene id, the title with a Copy timestamp suffix, and no portals")
    void copyIsANewSceneWithoutPortals() {
        // Prepare
        final LevelScene original = scene(DEFAULT);

        // Execute
        catalog.copy(original);

        // Verify
        verify(tab).setSceneId(null);
        final ArgumentCaptor<String> title = ArgumentCaptor.forClass(String.class);
        verify(tab, atLeastOnce()).setSceneTitle(title.capture());
        assertThat(title.getValue()).matches("World 1-1 - Copy \\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
        final ArgumentCaptor<List<Portal>> portals = portalsCaptor();
        verify(tab, atLeastOnce()).setPortals(portals.capture());
        assertThat(portals.getValue()).as("Every pipe, door and warp portal is left out").isEmpty();
    }

    @Test
    @DisplayName("Copying leaves the original scene's id and portals as they were")
    void originalIsUnchanged() {
        // Prepare
        final LevelScene original = scene(DEFAULT);
        final List<Portal> portalsBefore = List.copyOf(original.getPortals());

        // Execute
        catalog.copy(original);

        // Verify
        assertThat(original.getId()).isEqualTo("scene-1");
        assertThat(original.getTitle()).isEqualTo("World 1-1");
        assertThat(original.getPortals()).containsExactlyElementsOf(portalsBefore);
    }

    @Test
    @DisplayName("The copy opens in an unsaved tab, then the Save Scene window opens on that tab")
    void opensAnUnsavedTabAndTheSaveWindow() {
        // Prepare
        final LevelScene original = scene(DEFAULT);

        // Execute
        catalog.copy(original);

        // Verify
        final InOrder order = inOrder(levelSceneTabs, saveWindow);
        order.verify(levelSceneTabs).openUnsaved(tab);
        order.verify(saveWindow).setVisible(true);
        verify(levelSceneTabs, never()).track(any());
        verify(levelSceneService, never()).save(any());
    }

    @Test
    @DisplayName("A copy of the Toad House is a plain scene")
    void toadHouseCopyIsPlain() {
        // Prepare
        when(tab.getSceneType()).thenReturn(TOAD_HOUSE);

        // Execute
        catalog.copy(scene(TOAD_HOUSE));

        // Verify
        verify(tab).setSceneType(DEFAULT);
    }

    @Test
    @DisplayName("A copy of a fortress stays a fortress")
    void fortressCopyStaysAFortress() {
        // Prepare
        when(tab.getSceneType()).thenReturn(FORTRESS);

        // Execute
        catalog.copy(scene(FORTRESS));

        // Verify
        verify(tab).setSceneType(FORTRESS);
        verify(tab, never()).setSceneType(DEFAULT);
    }

    private LevelScene scene(final LevelType type) {
        return LevelScene.builder()
            .id("scene-1")
            .title("World 1-1")
            .type(type)
            .dimensions(new LevelSceneDimensions(4, 4))
            .portals(new ArrayList<>(List.of(
                portal(PORTAL_HORIZONTAL),
                portal(PORTAL_VERTICAL),
                portal(DOOR),
                portal(PORTAL_WARP)
            )))
            .build();
    }

    private Portal portal(final VirtualObjectType kind) {
        return Portal.builder()
            .type(IN)
            .virtualObjectType(kind)
            .levelSceneId("scene-1")
            .linksToId("partner")
            .coordinates(of(1, 3))
            .build();
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<List<Portal>> portalsCaptor() {
        return ArgumentCaptor.forClass((Class<List<Portal>>) (Class<?>) List.class);
    }
}
