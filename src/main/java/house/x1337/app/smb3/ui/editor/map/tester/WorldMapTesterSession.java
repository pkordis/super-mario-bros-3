package house.x1337.app.smb3.ui.editor.map.tester;

import com.jme3.scene.Spatial;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PlayerIdentityType;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelRunStart;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.map.run.WorldMapScene;
import house.x1337.app.smb3.model.event.LevelCompleted;
import house.x1337.app.smb3.model.event.WorldMapLevelEntryRequested;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tester.DebuggerPanel;
import house.x1337.app.smb3.ui.editor.level.tester.LevelSceneTesterSession;
import house.x1337.app.smb3.ui.editor.pane.MiddlePane;
import jakarta.annotation.PostConstruct;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.LEVEL_START;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;

/**
 * A world map run in the tester: the map first, then each Level entered from it, and back to the map on the Level's
 * cell once the level is finished or the player has died. A level restarts on R as in Run Level; R on the map does
 * nothing. See kb/world-map-runtime.md, "Entering a level and coming back".
 */
@Getter
@Prototype
public class WorldMapTesterSession extends LevelSceneTesterSession {
    private final String testerTitle = "World Map Tester";
    private final WorldMapRun worldMapRun;
    private final LevelSceneService levelSceneService;
    private boolean travelling;

    public WorldMapTesterSession(
        final GameEngine gameEngine,
        final DebuggerPanel debuggerPanel,
        final LevelSceneTabs levelSceneTabs,
        final MiddlePane middlePane,
        final WorldMapRun worldMapRun,
        final LevelSceneService levelSceneService
    ) {
        super(gameEngine, debuggerPanel, levelSceneTabs, middlePane);
        this.worldMapRun = worldMapRun;
        this.levelSceneService = levelSceneService;
    }

    @PostConstruct
    void subscribeToTheMap() {
        getGameEventBus().subscribe(WorldMapLevelEntryRequested.class, this::onLevelEntryRequested);
    }

    @Override
    public void requestLevelSceneRestart() {
        if (worldMapRun.isInLevel() && !travelling) {
            super.requestLevelSceneRestart();
        }
    }

    @Override
    public void onPlayerDied() {
        returnToTheMap(false, null);
    }

    @Override
    public void onLevelCompleted() {
        returnToTheMap(true, null);
    }

    @Override
    public void onLevelCompleted(final LevelCompleted event) {
        returnToTheMap(true, event.getCollector());
    }

    /**
     * Enters the Level's scene behind the closing border; a Level whose scene is no longer stored does nothing.
     */
    void onLevelEntryRequested(final WorldMapLevelEntryRequested event) {
        if (travelling || worldMapRun.isInLevel()) {
            return;
        }
        final Level level = event.getLevel();
        final Optional<LevelScene> levelScene = levelSceneService.findById(level.getLevelSceneId());
        if (levelScene.isEmpty()) {
            return;
        }
        travelling = true;
        worldMapRun.enter(level);
        getSoundPlayer().stopMusic();
        getSoundPlayer().play(LEVEL_START);
        fadingEngine().closeTheBorder(() -> getGameEngine().enqueue(() -> arriveInTheLevel(levelScene.get())));
    }

    void returnToTheMap(final boolean cleared, final PlayerIdentityType clearer) {
        if (travelling || !worldMapRun.isInLevel()) {
            return;
        }
        travelling = true;
        final PlayerMode modeAtTheEnd = getGameEngine().getAllPlayers().getFirst().getMode();
        fadingEngine().fadeOut(
            STANDARD,
            () -> getGameEngine().enqueue(() -> arriveOnTheMap(cleared, modeAtTheEnd, clearer))
        );
    }

    private void arriveInTheLevel(final LevelScene levelScene) {
        detachTheMap();
        runLevelScene(levelScene, new LevelRunStart(worldMapRun.getMode(), true));
        fadingEngine().fadeIn(STANDARD, () -> travelling = false);
    }

    private void arriveOnTheMap(
        final boolean cleared,
        final PlayerMode modeAtTheEnd,
        final PlayerIdentityType clearer
    ) {
        worldMapRun.returnFromLevel(cleared, modeAtTheEnd, clearer);
        leaveLevelScene();
        getGameEngine().buildWorldMap();
        fadingEngine().fadeIn(STANDARD, () -> travelling = false);
    }

    private void detachTheMap() {
        final Spatial map = getGameEngine().getRootNode().getChild(WorldMapScene.NODE_NAME);
        if (map != null) {
            map.removeFromParent();
        }
    }

    private FadingEngine fadingEngine() {
        return getGameEngine().getFadingEngine();
    }
}
