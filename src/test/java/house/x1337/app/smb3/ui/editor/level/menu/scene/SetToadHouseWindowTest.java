package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.menu.scene.SetToadHouseWindow.SceneEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Builds the real Set Toad House window over a mocked service. Skipped where there is no display, since a
 * {@code JDialog} cannot be created headless.
 */
class SetToadHouseWindowTest {
    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);

    @BeforeEach
    void prepare() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A JDialog needs a display");
        when(levelSceneService.findToadHouseId()).thenReturn(Optional.of("toad"));
        when(levelSceneService.findTitlesById()).thenReturn(Map.of("toad", "Toad's", "b", "beta", "a", "Alpha"));
        when(levelSceneService.findDefaultTitlesById()).thenReturn(Map.of("b", "beta", "a", "Alpha"));
    }

    @Test
    @DisplayName("The window lists the scenes that are not the Toad House, by title, and names the current one")
    void theWindowListsThePlainScenes() {
        // Execute
        final SetToadHouseWindow window = open();

        // Verify
        try {
            final List<String> titles = new ArrayList<>();
            for (int index = 0; index < window.getScenes().size(); index++) {
                titles.add(window.getScenes().get(index).title());
            }
            assertThat(titles).containsExactly("Alpha", "beta");
            assertThat(window.getCurrentLabel().getText()).contains("Toad's");
            assertThat(window.getSetButton().isEnabled()).as("Nothing selected yet").isFalse();
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("Set makes the selected scene the Toad House")
    void setMakesTheSelectedSceneTheToadHouse() {
        // Prepare
        final SetToadHouseWindow window = open();
        window.getSceneList().setSelectedValue(new SceneEntry("b", "beta"), false);

        // Execute
        window.setSelected();

        // Verify
        verify(levelSceneService).setToadHouse("b");
        assertThat(window.isDisplayable()).as("The window closes").isFalse();
    }

    @Test
    @DisplayName("Set with nothing selected changes nothing")
    void setWithNothingSelectedDoesNothing() {
        // Prepare
        final SetToadHouseWindow window = open();

        // Execute
        window.setSelected();

        // Verify
        try {
            verify(levelSceneService, never()).setToadHouse(anyString());
        } finally {
            window.dispose();
        }
    }

    private SetToadHouseWindow open() {
        final SetToadHouseWindow window = new SetToadHouseWindow(null, levelSceneService);
        window.init();
        return window;
    }
}
