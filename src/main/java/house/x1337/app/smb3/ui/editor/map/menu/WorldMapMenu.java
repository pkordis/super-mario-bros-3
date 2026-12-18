package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenu;

@Singleton
@RequiredArgsConstructor
public class WorldMapMenu extends JMenu {
    private final NewWorldMapMenuItem newWorldMapMenuItem;
    private final BrowseWorldMapsMenuItem browseWorldMapsMenuItem;
    private final ImportFromPngWorldMapMenuItem importFromPngWorldMapMenuItem;
    private final ClearWorldMapMenuItem clearWorldMapMenuItem;
    private final SetWorldMapSizeMenuItem setWorldMapSizeMenuItem;
    private final WorldMapActiveLayerMenu activeLayerMenu;
    private final WorldMapLayerVisibilityMenu layerVisibilityMenu;
    private final WorldMapNpcsMenu npcsMenu;
    private final CreateCustomWorldMapObjectMenuItem createCustomWorldMapObjectMenuItem;
    private final ImportInventoryItemMenuItem importInventoryItemMenuItem;
    private final WorldMapLevelsMenuItem levelsMenuItem;
    private final TestWorldMapMenuItem testWorldMapMenuItem;

    @PostConstruct
    void init() {
        setText("Map");
        add(newWorldMapMenuItem);
        add(browseWorldMapsMenuItem);
        add(importFromPngWorldMapMenuItem);
        addSeparator();
        add(clearWorldMapMenuItem);
        add(setWorldMapSizeMenuItem);
        addSeparator();
        add(activeLayerMenu);
        add(layerVisibilityMenu);
        addSeparator();
        add(npcsMenu);
        add(createCustomWorldMapObjectMenuItem);
        add(importInventoryItemMenuItem);
        add(levelsMenuItem);
        addSeparator();
        add(testWorldMapMenuItem);
    }
}
