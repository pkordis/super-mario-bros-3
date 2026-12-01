package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenu;

@Singleton
@RequiredArgsConstructor
public class WorldMapMenu extends JMenu {
    private final NewWorldMapMenuItem newWorldMapMenuItem;
    private final WorldMapActiveLayerMenu activeLayerMenu;
    private final WorldMapLayerVisibilityMenu layerVisibilityMenu;

    @PostConstruct
    void init() {
        setText("Map");
        add(newWorldMapMenuItem);
        addSeparator();
        add(activeLayerMenu);
        add(layerVisibilityMenu);
    }
}
