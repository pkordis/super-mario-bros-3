package house.x1337.app.smb3.ui.editor.map.menu.file;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapStartTileCheck;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.awt.event.InputEvent.CTRL_DOWN_MASK;
import static java.awt.event.KeyEvent.VK_S;
import static javax.swing.KeyStroke.getKeyStroke;

/**
 * Only in the File menu while a world map tab is active (see {@link WorldMapFileMenuContribution}), so it shares
 * Ctrl+S with Save Level Scene without a clash.
 */
@Singleton
@RequiredArgsConstructor
public class SaveWorldMapMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapStartTileCheck startTileCheck;

    @PostConstruct
    public void init() {
        setText("Save Map");
        setAccelerator(getKeyStroke(VK_S, CTRL_DOWN_MASK));
        addActionListener(e -> {
            if (worldMapTabs.hasActiveTab() && startTileCheck.passes(getParentFrame(), worldMapTabs.getActiveTab())) {
                final SaveWorldMapWindow saveWorldMapWindow = getBean(
                    SaveWorldMapWindow.class,
                    getParentFrame(),
                    worldMapTabs
                );
                saveWorldMapWindow.setVisible(true);
            }
        });
    }
}
