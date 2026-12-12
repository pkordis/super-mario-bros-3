package house.x1337.app.smb3.ui.editor.level.tester;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.pane.MiddlePane;
import house.x1337.app.smb3.ui.editor.tester.TesterSession;
import lombok.Getter;

@Getter
@Prototype
public class LevelSceneTesterSession extends TesterSession {
    private final String testerTitle = "Level Scene Tester";

    public LevelSceneTesterSession(
        final GameEngine gameEngine,
        final DebuggerPanel debuggerPanel,
        final LevelSceneTabs levelSceneTabs,
        final MiddlePane middlePane
    ) {
        super(
            gameEngine,
            debuggerPanel,
            levelSceneTabs,
            middlePane
        );
    }
}
