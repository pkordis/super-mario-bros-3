package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.component.GridSize;
import house.x1337.app.smb3.ui.editor.component.GridSizeDialog;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.ui.editor.map.menu.WorldMapSizeRules.MIN_COLUMNS;
import static house.x1337.app.smb3.ui.editor.map.menu.WorldMapSizeRules.MIN_ROWS;
import static java.awt.event.InputEvent.ALT_DOWN_MASK;
import static java.awt.event.InputEvent.CTRL_DOWN_MASK;
import static java.awt.event.KeyEvent.VK_N;
import static javax.swing.KeyStroke.getKeyStroke;

@Singleton
@RequiredArgsConstructor
public class NewWorldMapMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapSizeRules sizeRules;

    @PostConstruct
    void init() {
        setText("New Map...");
        setAccelerator(getKeyStroke(VK_N, CTRL_DOWN_MASK | ALT_DOWN_MASK));
        addActionListener(e -> promptNewMap());
    }

    private void promptNewMap() {
        GridSizeDialog
            .fromContext(getParentFrame(), "New Map")
            .configure(new GridSize(MIN_COLUMNS, MIN_ROWS), sizeRules)
            .ask()
            .ifPresent(size -> worldMapTabs.openNew(size.columns(), size.rows()));
    }
}
