package house.x1337.app.smb3.ui.editor.level.menu.file;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Builds the real Save Scene window over a mocked tab: the scroll mode choice lists every mode and opens on the tab's,
 * and the camera timeline row is enabled only for the camera timeline mode. Skipped where there is no display, since
 * a {@code JDialog} cannot be created headless.
 */
class SaveLevelSceneWindowTest {
    private final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A JDialog needs a display");
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(MusicTrackCellRenderer.class))
            .thenAnswer(invocation -> new MusicTrackCellRenderer());
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(BackgroundMusicComboBox.class), any()))
            .thenAnswer(invocation -> {
                final BackgroundMusicComboBox comboBox = new BackgroundMusicComboBox(new MusicTrackCellRenderer());
                comboBox.init();
                return comboBox;
            });
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(CameraTimelineReader.class))
            .thenAnswer(invocation -> new CameraTimelineReader());
        when(tab.getSceneId()).thenReturn("scene-1");
    }

    @AfterEach
    void tearDown() {
        if (staticBeanFactory != null) {
            staticBeanFactory.close();
        }
    }

    @Test
    @DisplayName("A new scene opens player driven, every mode offered, and the timeline row disabled")
    void aNewSceneOpensPlayerDriven() {
        // Prepare
        when(tab.getScrollMode()).thenReturn(PLAYER_DRIVEN);

        // Execute
        final SaveLevelSceneWindow window = open();

        // Verify
        try {
            final JComboBox<?> modes = scrollModeCombo(window);
            assertThat(modes.getSelectedItem()).isEqualTo(PLAYER_DRIVEN);
            assertThat(modes.getItemCount()).isEqualTo(ScrollMode.values().length);
            assertThat(modes.getItemAt(0)).as("Player driven comes first").isEqualTo(PLAYER_DRIVEN);
            assertThat(loadButton(window).isEnabled()).isFalse();
            assertThat(label(window, "None").isEnabled()).isFalse();
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("A scene scrolled by a timeline opens on its mode with the timeline row enabled and described")
    void aTimelineSceneOpensOnItsMode() {
        // Prepare
        when(tab.getScrollMode()).thenReturn(XY_TO_TIME_FUNCTION);
        when(tab.getCameraTimeline()).thenReturn(new CameraTimeline(List.of(
            new CameraTimelineEntry(0, 0, 239),
            new CameraTimelineEntry(1468, 3000, 239)
        )));

        // Execute
        final SaveLevelSceneWindow window = open();

        // Verify
        try {
            assertThat(scrollModeCombo(window).getSelectedItem()).isEqualTo(XY_TO_TIME_FUNCTION);
            assertThat(loadButton(window).isEnabled()).isTrue();
            assertThat(label(window, "2 entries, ticks 0 to 1468").isEnabled()).isTrue();
            scrollModeCombo(window).setSelectedItem(PLAYER_DRIVEN);
            assertThat(loadButton(window).isEnabled()).as("Disabled once another mode is chosen").isFalse();
        } finally {
            window.dispose();
        }
    }

    private SaveLevelSceneWindow open() {
        return new SaveLevelSceneWindow(null, mock(LevelSceneService.class), tab);
    }

    private JComboBox<?> scrollModeCombo(final SaveLevelSceneWindow window) {
        return componentsOf(window.getContentPane(), JComboBox.class).stream()
            .filter(comboBox -> !(comboBox instanceof BackgroundMusicComboBox))
            .findFirst()
            .orElseThrow();
    }

    private JButton loadButton(final SaveLevelSceneWindow window) {
        return componentsOf(window.getContentPane(), JButton.class).stream()
            .filter(button -> "Load...".equals(button.getText()))
            .findFirst()
            .orElseThrow();
    }

    private JLabel label(final SaveLevelSceneWindow window, final String text) {
        return componentsOf(window.getContentPane(), JLabel.class).stream()
            .filter(label -> text.equals(label.getText()))
            .findFirst()
            .orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> componentsOf(final Container container, final Class<T> type) {
        final List<T> found = new ArrayList<>();
        for (final Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add((T) component);
            }
            if (component instanceof final Container child) {
                found.addAll(componentsOf(child, type));
            }
        }
        return found;
    }
}
