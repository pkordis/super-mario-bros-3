package house.x1337.app.smb3.ui.editor.level.browse;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.component.browse.BrowseCatalog;
import house.x1337.app.smb3.ui.editor.component.browse.BrowsePreviewPanel;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Singleton
@RequiredArgsConstructor
public class LevelSceneCatalog implements BrowseCatalog<LevelScene> {
    private final LevelSceneService levelSceneService;
    private final LevelSceneTabs levelSceneTabs;

    @Override
    public String getEntryName() {
        return "Scene";
    }

    @Override
    public List<LevelScene> findPage(final int offset, final int pageSize) {
        return levelSceneService.findPage(offset, pageSize);
    }

    @Override
    public void open(final LevelScene entry) {
        levelSceneTabs.open(entry);
    }

    @Override
    public void delete(final LevelScene entry) {
        levelSceneService.delete(entry.getId());
    }

    @Override
    public void save(final LevelScene entry) {
        levelSceneService.save(entry);
    }

    @Override
    public String describeSize(final LevelScene entry) {
        return entry.getDimensions().columns() + " × " + entry.getDimensions().rows();
    }

    @Override
    public BrowsePreviewPanel<LevelScene> createPreviewPanel() {
        return new LevelScenePreviewPanel();
    }
}
