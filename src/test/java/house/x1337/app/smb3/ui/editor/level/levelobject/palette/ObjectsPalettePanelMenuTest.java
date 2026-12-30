package house.x1337.app.smb3.ui.editor.level.levelobject.palette;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.ui.editor.component.ScrollableFlowPanel;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.ObjectStampSource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindows;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_FREE_FALL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The right-click menu of an Objects palette entry: Edit, then Create Variant..., both of the entry's stamp. */
class ObjectsPalettePanelMenuTest {
    private final ColorVariantWindows windows = mock(ColorVariantWindows.class);
    private final ObjectStamp platform = ObjectStamp.builder().id("platform").objectType(WOODEN_PLATFORM_FREE_FALL).build();
    private final ObjectButton button = mock(ObjectButton.class);
    private MockedStatic<StaticBeanFactory> beans;
    private ObjectsPalettePanel panel;

    @BeforeEach
    void prepare() {
        when(button.getStamp()).thenReturn(platform);
        beans = mockStatic(StaticBeanFactory.class);
        beans.when(() -> StaticBeanFactory.getBean(ColorVariantWindows.class)).thenReturn(windows);
        beans.when(() -> StaticBeanFactory.getBean(ScrollableFlowPanel.class)).thenReturn(new ScrollableFlowPanel());
        panel = new ObjectsPalettePanel(
            mock(ObjectStampService.class),
            mock(PaletteSelectionService.class),
            mock(LevelSceneTabs.class)
        );
    }

    @AfterEach
    void release() {
        beans.close();
    }

    @Test
    @DisplayName("Edit opens the color variant window in edit mode on the entry's stamp")
    void editOpensTheEditMode() {
        // Prepare
        final JPopupMenu menu = panel.menuOf(button);
        final JMenuItem edit = (JMenuItem) menu.getComponent(0);

        // Execute
        edit.doClick();

        // Verify
        assertThat(edit.getText()).isEqualTo(ObjectsPalettePanel.EDIT);
        verify(windows).openEdit(new ObjectStampSource(platform));
    }

    @Test
    @DisplayName("Create Variant... still opens the creation on the entry's stamp")
    void createVariantStillOpensTheCreation() {
        // Prepare
        final JPopupMenu menu = panel.menuOf(button);
        final JMenuItem createVariant = (JMenuItem) menu.getComponent(1);

        // Execute
        createVariant.doClick();

        // Verify
        assertThat(menu.getComponentCount()).isEqualTo(2);
        assertThat(createVariant.getText()).isEqualTo(ObjectsPalettePanel.CREATE_VARIANT);
        verify(windows).openCreation(new ObjectStampSource(platform));
    }
}
