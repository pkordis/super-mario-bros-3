package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenu;

@Singleton
@RequiredArgsConstructor
public class WorldMapNpcsMenu extends JMenu {
    private final CreateWorldMapNpcFromImageMenuItem createFromImageMenuItem;

    @PostConstruct
    void init() {
        setText("NPCs");
        add(createFromImageMenuItem);
    }
}
