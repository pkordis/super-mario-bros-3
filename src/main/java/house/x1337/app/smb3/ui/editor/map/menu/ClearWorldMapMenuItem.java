package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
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
 * Empties the active map but keeps its identity, so saving afterwards overwrites the stored map.
 */
@Singleton
@RequiredArgsConstructor
public class ClearWorldMapMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;

    @PostConstruct
    void init() {
        setText("Clear Map");
        setAccelerator(getKeyStroke(VK_C, CTRL_DOWN_MASK | ALT_DOWN_MASK | SHIFT_DOWN_MASK));
        worldMapTabs.enableOnlyWhileActive(this);
        addActionListener(e -> {
            final int result = showConfirmDialog(getParentFrame(), "Clear all tiles?", "Clear Map", YES_NO_OPTION);
            if (result == YES_OPTION) {
                worldMapTabs.getActiveTab().clearMap();
            }
        });
    }
}
