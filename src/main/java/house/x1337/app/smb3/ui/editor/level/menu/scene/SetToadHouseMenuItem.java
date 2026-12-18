package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

@Singleton
@RequiredArgsConstructor
public class SetToadHouseMenuItem extends GameEditorWindowMenuItem {
    static final String TEXT = SetToadHouseWindow.TITLE + "...";

    private final LevelSceneService levelSceneService;

    @PostConstruct
    void init() {
        setText(TEXT);
        addActionListener(e -> getBean(SetToadHouseWindow.class, getParentFrame(), levelSceneService)
            .setVisible(true));
    }
}
