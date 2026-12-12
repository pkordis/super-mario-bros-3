package house.x1337.app.smb3.ui.editor.map.toolbar;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.factory.GameEngineFactory;
import house.x1337.app.smb3.game.map.run.WorldMapNpc;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.service.ConfigurationService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tester.DebuggerPanel;
import house.x1337.app.smb3.ui.editor.level.tester.input.automation.InputAutomationPanel;
import house.x1337.app.smb3.ui.editor.level.tester.physics.tuning.PhysicsTunerPanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapStartTileCheck;
import house.x1337.app.smb3.ui.editor.map.tester.WorldMapTesterSession;
import house.x1337.app.smb3.ui.editor.pane.MiddlePane;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import house.x1337.app.smb3.ui.editor.tester.TesterSession;
import house.x1337.app.smb3.ui.editor.toolbar.TestRunTarget;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;

/**
 * Runs the active world map, for the toolbar's Run Map and for Map &gt; Test World Map alike, from its Start tile. A
 * map without exactly one Start tile is refused with the Start tile error.
 */
@Singleton
@RequiredArgsConstructor
public class WorldMapTestRunTarget implements TestRunTarget {
    private final WorldMapStartTileCheck startTileCheck;

    @Override
    public boolean handles(final BaseEditorTab activeTab) {
        return activeTab instanceof WorldMapEditorTab;
    }

    @Override
    public String getLabel() {
        return "Run Map";
    }

    @Override
    public void run(final BaseEditorTab activeTab) {
        if (!(activeTab instanceof final WorldMapEditorTab tab) || !startTileCheck.passes(tab, tab)) {
            return;
        }
        startSession(toRun(tab));
    }

    /** The map as the tab holds it, saved or not, with its Levels and the NPCs whose stamps are still stored. */
    WorldMapRun toRun(final WorldMapEditorTab tab) {
        final List<WorldMapNpc> nonPlayableCharacters = tab.getLayer(ACTIVE_MAP_OBJECTS)
            .getEnemyPlacements()
            .stream()
            .flatMap(placement -> tab.findStampOf(placement).map(stamp -> new WorldMapNpc(placement, stamp)).stream())
            .toList();
        return getBean(
            WorldMapRun.class,
            tab,
            nonPlayableCharacters
        );
    }

    void startSession(final WorldMapRun run) {
        final GameEngine gameEngine = GameEngineFactory.start();
        gameEngine.setWorldMapRun(run);
        final TesterSession session = getBean(
            WorldMapTesterSession.class,
            gameEngine,
            getBean(
                DebuggerPanel.class,
                getBean(PhysicsTunerPanel.class, getBean(ConfigurationService.class)),
                getBean(InputAutomationPanel.class)
            ),
            getBean(LevelSceneTabs.class),
            getBean(MiddlePane.class),
            run,
            getBean(LevelSceneService.class)
        );
        session.start();
    }
}
