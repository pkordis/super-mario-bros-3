package house.x1337.app.smb3.ui.editor.map.browse;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.component.browse.BrowseCatalog;
import house.x1337.app.smb3.ui.editor.component.browse.BrowsePreviewPanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Singleton
@RequiredArgsConstructor
public class WorldMapCatalog implements BrowseCatalog<WorldMap> {
    private final WorldMapService worldMapService;
    private final WorldMapTabs worldMapTabs;

    @Override
    public String getEntryName() {
        return "Map";
    }

    @Override
    public List<WorldMap> findPage(final int offset, final int pageSize) {
        return worldMapService.findPage(offset, pageSize);
    }

    @Override
    public void open(final WorldMap entry) {
        worldMapTabs.open(entry);
    }

    @Override
    public void delete(final WorldMap entry) {
        worldMapService.delete(entry.getId());
    }

    @Override
    public void save(final WorldMap entry) {
        worldMapService.save(entry);
    }

    @Override
    public String describeSize(final WorldMap entry) {
        return entry.getDimensions().columns() + " × " + entry.getDimensions().rows();
    }

    @Override
    public BrowsePreviewPanel<WorldMap> createPreviewPanel() {
        return new WorldMapPreviewPanel();
    }
}
