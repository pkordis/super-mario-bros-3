package house.x1337.app.smb3.ui.editor.component.browse;

import house.x1337.app.smb3.model.game.TitledEntry;
import lombok.Getter;

import javax.swing.JDialog;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.COPY;
import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.DELETE;
import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.LOAD_MORE;
import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.OPEN;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.YES_NO_OPTION;
import static javax.swing.JOptionPane.YES_OPTION;
import static javax.swing.JOptionPane.showConfirmDialog;

/**
 * A paged table of the entries a {@link BrowseCatalog} stores, newest first, with a preview of the selected one.
 * Open, Delete and, for a {@link CopyableCatalog}, Copy act on the selection; a double click on its title or
 * description edits it.
 */
@Getter
public final class BrowseWindow<T extends TitledEntry> extends JDialog implements ComponentsBuilder<T> {
    private static final int PAGE_SIZE = 25;

    private final JTable table = buildTable();
    private final ButtonsBar buttonsBar = new ButtonsBar();
    private final BrowsePreviewPanel<T> previewPanel;
    private final BrowseCatalog<T> catalog;
    private final List<T> loadedEntries = new ArrayList<>();

    private int currentOffset = 0;

    public BrowseWindow(final Frame owner, final BrowseCatalog<T> catalog) {
        super(owner, "Browse " + catalog.getEntryName() + "s", true);
        this.catalog = catalog;
        previewPanel = catalog.createPreviewPanel();
        buttonsBar.disable(COPY, DELETE, OPEN);
        buttonsBar.getButton(COPY).setVisible(catalog instanceof CopyableCatalog);
        buttonsBar.onActionEvent(OPEN, this::openSelected);
        buttonsBar.onActionEvent(COPY, this::copySelected);
        buttonsBar.onActionEvent(DELETE, this::deleteSelected);
        buttonsBar.onActionEvent(LOAD_MORE, this::loadNextPage);

        setResizable(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContentPanel(table, previewPanel, buttonsBar));
        setMinimumSize(new Dimension(840, 500));
        setPreferredSize(new Dimension(980, 580));
        pack();
        setLocationRelativeTo(owner);

        loadNextPage();
    }

    private void loadNextPage() {
        final List<T> page = catalog.findPage(currentOffset, PAGE_SIZE);
        for (final T entry : page) {
            loadedEntries.add(entry);
            getTableModel().addRow(buildRow(entry));
        }
        currentOffset += page.size();

        // A partial page was the last one
        buttonsBar.enable(page.size() == PAGE_SIZE, LOAD_MORE);
    }

    @Override
    public void onRowSelected(final int viewRow) {
        if (viewRow < 0 || viewRow >= loadedEntries.size()) {
            previewPanel.renderPreview(null);
            buttonsBar.disable(COPY, DELETE, OPEN);
            return;
        }
        previewPanel.renderPreview(loadedEntries.get(viewRow));
        buttonsBar.enable(COPY, DELETE, OPEN);
    }

    @Override
    public DefaultTableModel getTableModel() {
        return (DefaultTableModel) table.getModel();
    }

    private void openSelected() {
        final int viewRow = table.getSelectedRow();
        if (viewRow < 0 || viewRow >= loadedEntries.size()) {
            return;
        }
        catalog.open(loadedEntries.get(viewRow));
        dispose();
    }

    private void copySelected() {
        final int viewRow = table.getSelectedRow();
        if (viewRow < 0 || viewRow >= loadedEntries.size() || !(catalog instanceof final CopyableCatalog<T> copyable)) {
            return;
        }
        final T entry = loadedEntries.get(viewRow);
        // The copy may open a modal window of its own, which must not sit over this one
        dispose();
        copyable.copy(entry);
    }

    private void deleteSelected() {
        final int row = table.getSelectedRow();
        if (row < 0 || row >= loadedEntries.size()) {
            return;
        }
        final T entry = loadedEntries.get(row);
        if (confirmDelete(entry)) {
            catalog.delete(entry);
            refreshView();
        }
    }

    private boolean confirmDelete(final T entry) {
        final String entryName = catalog.getEntryName();
        final String displayName = entry.getTitle() != null && !entry.getTitle().isBlank()
            ? entry.getTitle()
            : entry.getId();
        final int choice = showConfirmDialog(
            this,
            "Delete " + entryName + " \"" + displayName + "\"?\nThis action cannot be undone.",
            "Delete " + entryName,
            YES_NO_OPTION,
            WARNING_MESSAGE
        );
        return choice == YES_OPTION;
    }

    private void refreshView() {
        loadedEntries.clear();
        getTableModel().setRowCount(0);
        currentOffset = 0;
        previewPanel.renderPreview(null);
        buttonsBar.disable(COPY, DELETE, OPEN);
        loadNextPage();
    }

    @Override
    public void onFieldValueChangeRequest(
        final T entry,
        final Field field,
        final String newValue
    ) {
        switch (field) {
            case TITLE -> entry.setTitle(newValue);
            case DESCRIPTION -> entry.setDescription(newValue);
        }
        catalog.save(entry);
    }
}
