package house.x1337.app.smb3.ui.editor.component.browse;

import house.x1337.app.smb3.model.game.TitledEntry;

/**
 * A {@link BrowseCatalog} whose entries can be copied, which gives its {@link BrowseWindow} a Copy button.
 */
public interface CopyableCatalog<T extends TitledEntry> extends BrowseCatalog<T> {
    /** Called once the browse window is closed. */
    void copy(T entry);
}
