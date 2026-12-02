package house.x1337.app.smb3.ui.editor.component.browse;

import house.x1337.app.smb3.model.game.TitledEntry;

import javax.swing.JPanel;

public abstract class BrowsePreviewPanel<T extends TitledEntry> extends JPanel {
    /**
     * @param entry the entry to draw, or {@code null} to show that none is selected
     */
    public abstract void renderPreview(T entry);
}
