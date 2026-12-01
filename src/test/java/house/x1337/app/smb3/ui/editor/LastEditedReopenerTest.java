package house.x1337.app.smb3.ui.editor;

import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** At start every editor reopens what it last edited, and the tab saved last is the one left selected. */
class LastEditedReopenerTest {
    private final EditorTabSystem editorTabSystem = mock(EditorTabSystem.class);
    private final BaseEditorTab sceneTab = mock(BaseEditorTab.class);
    private final BaseEditorTab mapTab = mock(BaseEditorTab.class);
    private final List<BaseEditorTab> opened = new ArrayList<>();

    @Test
    @DisplayName("With a map saved after the scene, both open and the map's tab is selected")
    void theMapIsNewer() {
        // Prepare
        final LastEditedReopener reopener = reopener(lastEdited(100L, sceneTab), lastEdited(200L, mapTab));

        // Execute
        reopener.reopen();

        // Verify
        assertThat(opened).containsExactly(sceneTab, mapTab);
        verify(editorTabSystem).select(mapTab);
        verify(editorTabSystem, never()).select(sceneTab);
    }

    @Test
    @DisplayName("With a scene saved after the map, both open and the scene's tab is selected")
    void theSceneIsNewer() {
        // Prepare
        final LastEditedReopener reopener = reopener(lastEdited(300L, sceneTab), lastEdited(200L, mapTab));

        // Execute
        reopener.reopen();

        // Verify
        assertThat(opened).containsExactly(sceneTab, mapTab);
        verify(editorTabSystem).select(sceneTab);
        verify(editorTabSystem, never()).select(mapTab);
    }

    @Test
    @DisplayName("With only a scene stored, only the scene opens and is selected")
    void onlyOneIsStored() {
        // Prepare
        final LastEditedReopener reopener = reopener(lastEdited(100L, sceneTab), Optional::empty);

        // Execute
        reopener.reopen();

        // Verify
        assertThat(opened).containsExactly(sceneTab);
        verify(editorTabSystem).select(sceneTab);
    }

    @Test
    @DisplayName("With nothing stored, nothing opens and nothing is selected")
    void nothingIsStored() {
        // Prepare
        final LastEditedReopener reopener = reopener(Optional::empty, Optional::empty);

        // Execute
        reopener.reopen();

        // Verify
        assertThat(opened).isEmpty();
        verify(editorTabSystem, never()).select(any());
    }

    @Test
    @DisplayName("Saved at the same time, the editor listed first wins")
    void aTieGoesToTheFirst() {
        // Prepare
        final LastEditedReopener reopener = reopener(lastEdited(100L, sceneTab), lastEdited(100L, mapTab));

        // Execute
        reopener.reopen();

        // Verify
        verify(editorTabSystem).select(sceneTab);
    }

    private LastEditedReopener reopener(final EditorStartup... startups) {
        return new LastEditedReopener(editorTabSystem, List.of(startups));
    }

    private EditorStartup lastEdited(final long updatedAt, final BaseEditorTab tab) {
        return () -> Optional.of(new LastEdited(updatedAt, () -> {
            opened.add(tab);
            return tab;
        }));
    }
}
