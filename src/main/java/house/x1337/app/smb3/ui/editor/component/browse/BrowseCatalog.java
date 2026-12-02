package house.x1337.app.smb3.ui.editor.component.browse;

import house.x1337.app.smb3.model.game.TitledEntry;

import java.util.List;

/**
 * What a {@link BrowseWindow} lists, and what its buttons do: level scenes or world maps.
 */
public interface BrowseCatalog<T extends TitledEntry> {
    BrowsePreviewPanel<T> createPreviewPanel();
    List<T> findPage(int offset, int pageSize);
    String describeSize(T entry);
    String getEntryName();
    void delete(T entry);
    void open(T entry);
    void save(T entry);
}
