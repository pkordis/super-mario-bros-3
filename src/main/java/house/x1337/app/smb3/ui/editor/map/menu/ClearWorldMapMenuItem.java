package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.map.level.WorldMapLevelEditing;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static java.awt.event.InputEvent.ALT_DOWN_MASK;
import static java.awt.event.InputEvent.CTRL_DOWN_MASK;
import static java.awt.event.InputEvent.SHIFT_DOWN_MASK;
import static java.awt.event.KeyEvent.VK_C;
import static javax.swing.JOptionPane.YES_NO_OPTION;
import static javax.swing.JOptionPane.YES_OPTION;
import static javax.swing.JOptionPane.showConfirmDialog;
import static javax.swing.KeyStroke.getKeyStroke;

/**
 * Empties the active map but keeps its identity, so saving afterwards overwrites the stored map. The map's Levels are
 * deleted from the database at once.
 */
@Singleton
@RequiredArgsConstructor
public class ClearWorldMapMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapLevelEditing levelEditing;

    @PostConstruct
    void init() {
        setText("Clear Map");
        setAccelerator(getKeyStroke(VK_C, CTRL_DOWN_MASK | ALT_DOWN_MASK | SHIFT_DOWN_MASK));
        worldMapTabs.enableOnlyWhileActive(this);
        addActionListener(e -> {
            final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
            final int result = showConfirmDialog(getParentFrame(), confirmation(tab), "Clear Map", YES_NO_OPTION);
            if (result == YES_OPTION) {
                levelEditing.delete(tab.getLevels());
                tab.clearMap();
            }
        });
    }

    String confirmation(final WorldMapEditorTab tab) {
        final int levels = tab.getLevels().size();
        if (levels == 0) {
            return "Clear all tiles?";
        }
        return "Clear all tiles? This will also delete the map's " + levels + (levels == 1 ? " Level" : " Levels")
            + " from the database.";
    }
}
