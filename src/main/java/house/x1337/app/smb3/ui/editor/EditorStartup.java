package house.x1337.app.smb3.ui.editor;

import java.util.Optional;

/**
 * What an editor reopens when the editor window is built: its last edited item, if it has one. See
 * {@link LastEditedReopener}.
 */
public interface EditorStartup {
    Optional<LastEdited> findLastEdited();
}
