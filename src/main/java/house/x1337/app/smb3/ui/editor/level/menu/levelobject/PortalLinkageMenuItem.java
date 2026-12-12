package house.x1337.app.smb3.ui.editor.level.menu.levelobject;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.level.virtualobject.linkage.PortalLinkageWindow;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;

@Singleton
public class PortalLinkageMenuItem extends GameEditorWindowMenuItem {
    @PostConstruct
    void init() {
        setText("Pipe Portal Linkage");
        addActionListener(e -> PortalLinkageWindow.launch(getParentFrame()).setVisible(true));
    }
}
