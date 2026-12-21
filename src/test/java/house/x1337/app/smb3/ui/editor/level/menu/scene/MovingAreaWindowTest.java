package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.ui.editor.level.menu.scene.MovingAreaWindow.Corner;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorGrid;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.awt.GraphicsEnvironment;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Builds the real Configure Moving Area window over a mocked tab. Skipped where there is no display, since a
 * {@code JDialog} cannot be created headless.
 */
class MovingAreaWindowTest {
    private final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);

    @BeforeEach
    void prepare() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A JDialog needs a display");
        when(tab.getLevelSceneDimensions()).thenReturn(new LevelSceneDimensions(20, 12));
        when(tab.getLevelSceneEditorGrid()).thenReturn(mock(LevelSceneEditorGrid.class));
    }

    @Test
    @DisplayName("Clicked cells fill the corners in turn; Set is enabled once all four are set, and stores the area")
    void cornersAreFilledInTurnAndSet() {
        // Prepare
        final MovingAreaWindow window = open();
        verify(tab).setCellPicker(any());

        // Execute
        window.pick(of(2, 1));
        window.pick(of(9, 1));
        window.pick(of(2, 4));
        final boolean enabledBeforeTheLast = window.getSetButton().isEnabled();
        window.pick(of(9, 4));
        window.set();

        // Verify
        final ArgumentCaptor<MovingArea> stored = ArgumentCaptor.forClass(MovingArea.class);
        verify(tab).setMovingArea(stored.capture());
        assertThat(enabledBeforeTheLast).isFalse();
        assertThat(stored.getValue().getUpperLeft()).isEqualTo(of(2, 1));
        assertThat(stored.getValue().getLowerRight()).isEqualTo(of(9, 4));
        assertThat(stored.getValue().getTravelPixels()).isEqualTo(MovingArea.DEFAULT_TRAVEL_PIXELS);
        assertThat(window.isDisplayable()).as("The window closes").isFalse();
    }

    @Test
    @DisplayName("An area already set opens with its corners and settings, and Remove takes it away")
    void anAreaAlreadySetOpensPopulated() {
        // Prepare
        final MovingArea area = MovingArea.builder()
            .upperLeft(of(3, 2))
            .lowerRight(of(7, 5))
            .travelPixels(48)
            .playLimitSound(false)
            .shake(false)
            .build();
        when(tab.getMovingArea()).thenReturn(area);
        final MovingAreaWindow window = open();

        // Execute
        final boolean removable = window.getRemoveButton().isEnabled();
        final MovingArea shown = window.toMovingArea();
        final String upperRight = window.getCornerButtons().get(Corner.UPPER_RIGHT).getText();
        window.remove();

        // Verify
        assertThat(removable).isTrue();
        assertThat(shown).isEqualTo(area);
        assertThat(upperRight).contains("(7, 2)");
        verify(tab).setMovingArea(null);
    }

    @Test
    @DisplayName("With no area set, Remove is disabled and the sound choices wait for the tick box")
    void withNoAreaRemoveIsDisabled() {
        // Execute
        final MovingAreaWindow window = open();

        // Verify
        try {
            assertThat(window.getRemoveButton().isEnabled()).isFalse();
            assertThat(window.getSoundBox().isSelected()).as("The preset plays a sound").isTrue();
            window.getSoundBox().doClick();
            assertThat(window.getSoundCombo().isEnabled()).isFalse();
            assertThat(window.getLowestBox().isEnabled()).isFalse();
        } finally {
            window.dispose();
        }
    }

    private MovingAreaWindow open() {
        final MovingAreaWindow window = new MovingAreaWindow(null, tab);
        window.init();
        return window;
    }
}
