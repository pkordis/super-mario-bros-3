package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.map.level.WorldMapLevelEditing;
import house.x1337.app.smb3.ui.editor.map.level.WorldMapLevelsWindow;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

@Singleton
@RequiredArgsConstructor
public class WorldMapLevelsMenuItem extends GameEditorWindowMenuItem {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapLevelEditing levelEditing;
    private final LevelSceneService levelSceneService;
    private final LevelSceneTabs levelSceneTabs;

    @PostConstruct
    void init() {
        setText("Levels...");
        worldMapTabs.enableOnlyWhileActive(this);
        addActionListener(e -> {
            if (worldMapTabs.hasActiveTab()) {
                getBean(
                    WorldMapLevelsWindow.class,
                    getParentFrame(),
                    worldMapTabs.getActiveTab(),
                    levelEditing,
                    levelSceneService,
                    levelSceneTabs
                ).setVisible(true);
            }
        });
    }
}
