package house.x1337.app.smb3.ui.editor.map.menu.file;

import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Builds the real Save Map window over a mocked tab: the world spinner runs from 1 to 9 and opens on the tab's number,
 * and Save hands the chosen number on with the title. Skipped where there is no display, since a {@code JDialog}
 * cannot be created headless.
 */
class SaveWorldMapWindowTest {
    private final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
    private final WorldMapEditorTab tab = mock(WorldMapEditorTab.class);

    @BeforeEach
    void prepare() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A JDialog needs a display");
        when(worldMapTabs.getActiveTab()).thenReturn(tab);
    }

    @Test
    @DisplayName("The world spinner runs from 1 to 9 and opens on the map's number")
    void opensOnTheMapsNumber() {
        // Prepare
        when(tab.getMapNumber()).thenReturn(4);

        // Execute
        final SaveWorldMapWindow window = open();

        // Verify
        try {
            final SpinnerNumberModel model = (SpinnerNumberModel) spinner(window).getModel();
            assertThat(model.getNumber()).isEqualTo(4);
            assertThat(model.getMinimum()).isEqualTo(1);
            assertThat(model.getMaximum()).isEqualTo(9);
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("A map stored without a number opens on World 1")
    void anUnnumberedMapOpensOnOne() {
        // Prepare
        when(tab.getMapNumber()).thenReturn(0);

        // Execute
        final SaveWorldMapWindow window = open();

        // Verify
        try {
            assertThat(spinner(window).getValue()).isEqualTo(1);
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("Save stores the map under the world chosen in the spinner")
    void saveHandsOnTheNumber() {
        // Prepare
        final SaveWorldMapWindow window = open();
        spinner(window).setValue(7);
        titleField(window).setText("World 7");

        // Execute
        button(window, "Save").doClick();

        // Verify
        verify(worldMapTabs).save(eq(tab), eq(7), eq("World 7"), isNull(), isNull());
        assertThat(window.isDisplayable()).as("Closed after saving").isFalse();
    }

    private SaveWorldMapWindow open() {
        final SaveWorldMapWindow window = new SaveWorldMapWindow(null, worldMapTabs);
        window.init();
        return window;
    }

    private JSpinner spinner(final SaveWorldMapWindow window) {
        return componentsOf(window.getContentPane(), JSpinner.class).getFirst();
    }

    /** The title field, not the spinner's own text field, which is a subclass. */
    private JTextField titleField(final SaveWorldMapWindow window) {
        return componentsOf(window.getContentPane(), JTextField.class).stream()
            .filter(field -> field.getClass() == JTextField.class)
            .findFirst()
            .orElseThrow();
    }

    private JButton button(final SaveWorldMapWindow window, final String text) {
        return componentsOf(window.getContentPane(), JButton.class).stream()
            .filter(button -> text.equals(button.getText()))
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
