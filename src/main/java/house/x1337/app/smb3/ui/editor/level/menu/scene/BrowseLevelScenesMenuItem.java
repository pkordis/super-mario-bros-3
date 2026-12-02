package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.component.browse.BrowseWindow;
import house.x1337.app.smb3.ui.editor.level.browse.LevelSceneCatalog;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class BrowseLevelScenesMenuItem extends GameEditorWindowMenuItem {
    private final LevelSceneCatalog levelSceneCatalog;

    @PostConstruct
    void init() {
        setText("Browse Scenes...");
        addActionListener(e -> new BrowseWindow<>(getParentFrame(), levelSceneCatalog).setVisible(true));
    }
}
