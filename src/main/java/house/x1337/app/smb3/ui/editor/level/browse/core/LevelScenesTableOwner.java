package house.x1337.app.smb3.ui.editor.level.browse.core;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import lombok.Getter;

import javax.swing.table.DefaultTableModel;
import java.util.List;

public interface LevelScenesTableOwner {
    DefaultTableModel getTableModel();
    List<LevelScene> getLoadedLevelScenes();
    void onFieldValueChangeRequest(LevelScene levelScene, Field field, String newValue);
    void onRowSelected(int viewRow);

    @Getter
    @GameEnum
    enum Field {
        DESCRIPTION,
        TITLE;

        private int columnIndex;
        private String label;

        public static Field fromColumnIndex(int columnIndex) {
            for (final Field field : Field.values()) {
                if (field.getColumnIndex() == columnIndex) {
                    return field;
                }
            }
            return null;
        }
    }
}
