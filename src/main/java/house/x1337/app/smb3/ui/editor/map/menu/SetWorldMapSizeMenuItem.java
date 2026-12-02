package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.component.GridResizer;
import house.x1337.app.smb3.ui.editor.component.GridSizeDialog;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class SetWorldMapSizeMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapSizeRules sizeRules;
    private final GridResizer gridResizer;

    @PostConstruct
    void init() {
        setText("Set Size...");
        worldMapTabs.enableOnlyWhileActive(this);
        addActionListener(e -> promptSize());
    }

    private void promptSize() {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        GridSizeDialog
            .fromContext(getParentFrame(), "Set Map Size")
            .configure(tab.getGridSize(), sizeRules)
            .ask()
            .ifPresent(size -> gridResizer.resize(getParentFrame(), tab, size, "Cannot Resize Map"));
    }
}
