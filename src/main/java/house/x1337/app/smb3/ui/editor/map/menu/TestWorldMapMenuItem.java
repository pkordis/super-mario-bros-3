package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.map.toolbar.WorldMapTestRunTarget;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static java.awt.event.InputEvent.ALT_DOWN_MASK;
import static java.awt.event.InputEvent.CTRL_DOWN_MASK;
import static java.awt.event.KeyEvent.VK_F9;
import static javax.swing.KeyStroke.getKeyStroke;

@Singleton
@RequiredArgsConstructor
public class TestWorldMapMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapTestRunTarget worldMapTestRunTarget;

    @PostConstruct
    void init() {
        setText("Test World Map");
        setAccelerator(getKeyStroke(VK_F9, CTRL_DOWN_MASK | ALT_DOWN_MASK));
        worldMapTabs.enableOnlyWhileActive(this);
        addActionListener(e -> {
            if (worldMapTabs.hasActiveTab()) {
                worldMapTestRunTarget.run(worldMapTabs.getActiveTab());
            }
        });
    }
}
