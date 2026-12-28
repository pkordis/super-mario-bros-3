package house.x1337.app.smb3.ui.editor.level.browse;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;
import house.x1337.app.smb3.ui.editor.component.browse.BrowsePreviewPanel;
import house.x1337.app.smb3.ui.editor.component.browse.CopyableCatalog;
import house.x1337.app.smb3.ui.editor.level.menu.file.SaveLevelSceneWindow;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.util.factory.LevelSceneEditorTabFactory;
import lombok.RequiredArgsConstructor;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelType.TOAD_HOUSE;
import static java.time.LocalDateTime.now;

/**
 * The level scenes the Browse Scenes window lists. A copy opens in a new unsaved tab, with the Save Scene window over
 * it; see kb/editor.md, section 5, "Copy".
 */
@Singleton
@RequiredArgsConstructor
public class LevelSceneCatalog implements CopyableCatalog<LevelScene> {
    private static final DateTimeFormatter COPY_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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
    public void copy(final LevelScene entry) {
        final LevelSceneEditorTab tab = LevelSceneEditorTabFactory.fromScene(entry);
        tab.setSceneId(null);
        tab.setSceneTitle(tab.resolveTitle() + " - Copy " + now().format(COPY_TIMESTAMP));
        tab.setPortals(new ArrayList<>());
        if (tab.getSceneType() == TOAD_HOUSE) {
            tab.setSceneType(DEFAULT);
        }
        levelSceneTabs.openUnsaved(tab);
        SaveLevelSceneWindow.launch(getBean(GameEditorWindow.class), tab).setVisible(true);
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
