package house.x1337.app.smb3.ui.editor.component.browse.core;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.model.game.TitledEntry;
import lombok.Getter;

import javax.swing.table.DefaultTableModel;
import java.util.List;

public interface BrowseTableOwner<T extends TitledEntry> {
    DefaultTableModel getTableModel();
    List<T> getLoadedEntries();
    void onFieldValueChangeRequest(T entry, Field field, String newValue);
    void onRowSelected(int viewRow);

    @Getter
    @GameEnum
    enum Field {
        DESCRIPTION,
        TITLE;

        private int columnIndex;
        private String label;

        public static Field fromColumnIndex(final int columnIndex) {
            for (final Field field : Field.values()) {
                if (field.getColumnIndex() == columnIndex) {
                    return field;
                }
            }
            return null;
        }
    }
}
