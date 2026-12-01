package house.x1337.app.smb3.ui.editor;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

/**
 * Opens what every editor last edited, each in its tab, and leaves the one saved last selected. On a tie the editor
 * listed first wins.
 */
@Singleton
@RequiredArgsConstructor
public class LastEditedReopener {
    private final EditorTabSystem editorTabSystem;
    private final List<EditorStartup> editorStartups;

    public void reopen() {
        BaseEditorTab latestTab = null;
        long latestUpdate = Long.MIN_VALUE;
        for (final EditorStartup startup : editorStartups) {
            final Optional<LastEdited> lastEdited = startup.findLastEdited();
            if (lastEdited.isEmpty()) {
                continue;
            }
            final BaseEditorTab tab = lastEdited.get().opener().get();
            if (latestTab == null || lastEdited.get().updatedAt() > latestUpdate) {
                latestTab = tab;
                latestUpdate = lastEdited.get().updatedAt();
            }
        }
        if (latestTab != null) {
            editorTabSystem.select(latestTab);
        }
    }
}
