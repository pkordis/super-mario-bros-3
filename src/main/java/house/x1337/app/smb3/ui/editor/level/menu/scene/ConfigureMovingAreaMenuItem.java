package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

@Singleton
@RequiredArgsConstructor
public class ConfigureMovingAreaMenuItem extends GameEditorWindowMenuItem {
    static final String TEXT = MovingAreaWindow.TITLE + "...";

    private final LevelSceneTabs levelSceneTabs;

    @PostConstruct
    void init() {
        setText(TEXT);
        levelSceneTabs.enableOnlyWhileActive(this);
        addActionListener(e -> getBean(MovingAreaWindow.class, getParentFrame(), levelSceneTabs.getActiveTab())
            .setVisible(true));
    }
}
