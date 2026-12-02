package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.component.GridResizer;
import house.x1337.app.smb3.ui.editor.component.GridSizeDialog;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class SetLevelSceneSizeMenuItem extends GameEditorWindowMenuItem {
    private final LevelSceneTabs levelSceneTabs;
    private final LevelSceneSizeRules sizeRules;
    private final GridResizer gridResizer;

    @PostConstruct
    public void init() {
        setText("Set Size...");
        levelSceneTabs.enableOnlyWhileActive(this);
        addActionListener(e -> promptSize());
    }

    private void promptSize() {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        GridSizeDialog
            .fromContext(getParentFrame(), "Set Level Scene Size")
            .configure(tab.getGridSize(), sizeRules)
            .ask()
            .ifPresent(size -> gridResizer.resize(getParentFrame(), tab, size, "Cannot Resize Scene"));
    }
}
