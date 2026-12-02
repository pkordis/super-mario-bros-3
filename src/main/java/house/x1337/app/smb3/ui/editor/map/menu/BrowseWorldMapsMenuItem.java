package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.component.browse.BrowseWindow;
import house.x1337.app.smb3.ui.editor.map.browse.WorldMapCatalog;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class BrowseWorldMapsMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapCatalog worldMapCatalog;

    @PostConstruct
    void init() {
        setText("Browse Maps...");
        addActionListener(e -> new BrowseWindow<>(getParentFrame(), worldMapCatalog).setVisible(true));
    }
}
