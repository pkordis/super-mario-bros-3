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
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.model.event.GameOverEvent;
import house.x1337.app.smb3.model.event.LevelCompletedEvent;
import house.x1337.app.smb3.model.event.SpadeGameEndedEvent;
import house.x1337.app.smb3.model.event.WorldMapLevelCompletionRequestedEvent;
import house.x1337.app.smb3.model.event.WorldMapLevelEntryRequestedEvent;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tester.DebuggerPanel;
import house.x1337.app.smb3.ui.editor.pane.MiddlePane;
import house.x1337.app.smb3.ui.editor.tester.TesterSession;
import jakarta.annotation.PostConstruct;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.LEVEL_START;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;

/**
 * A world map run in the tester: the map first, then each Level entered from it, and back to the map once the level
 * is finished or the player has died. A death costs a life while the screen is black; a death with no lives left is
 * the game over, which closes the tester. A level restarts on R as in Run Level; R on the map does nothing. A spade
 * panel plays the spade game instead of a level, and comes back to the map cleared, won or lost. See
 * kb/world-map-runtime.md, "Entering a level and coming back", and kb/spade-game.md.
 */
@Getter
@Prototype
public class WorldMapTesterSession extends TesterSession {
    private final String testerTitle = "World Map Tester";
    private final WorldMapRun worldMapRun;
    private final LevelSceneService levelSceneService;
    private boolean travelling;
    private boolean inTheSpadeGame;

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
        getGameEventBus().subscribe(WorldMapLevelEntryRequestedEvent.class, this::onLevelEntryRequested);
        getGameEventBus().subscribe(WorldMapLevelCompletionRequestedEvent.class, this::onLevelCompletionRequested);
        getGameEventBus().subscribe(GameOverEvent.class, event -> onGameOver());
        getGameEventBus().subscribe(SpadeGameEndedEvent.class, event -> onSpadeGameEnded());
    }

    void onGameOver() {
        getGameEngine().stop();
    }

    @Override
    public void requestLevelSceneRestart() {
        if (worldMapRun.isInLevel() && !travelling && !inTheSpadeGame) {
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
    public void onLevelCompleted(final LevelCompletedEvent event) {
        returnToTheMap(true, event.getCollector());
    }

    /**
     * Enters the Level's scene behind the closing border; a Toad House enters the Toad House scene, whatever the
     * Level holds. A Level whose scene is no longer stored, or a Toad House while none is set, does nothing.
     */
    void onLevelEntryRequested(final WorldMapLevelEntryRequestedEvent event) {
        if (travelling || worldMapRun.isInLevel()) {
            return;
        }
        final Level level = event.getLevel();
        if (worldMapRun.isSpadeGame(level)) {
            enterTheSpadeGame(level);
            return;
        }
        final Optional<LevelScene> levelScene = worldMapRun.isToadHouse(level)
            ? levelSceneService.findToadHouse()
            : levelSceneService.findById(level.getLevelSceneId());
        if (levelScene.isEmpty()) {
            return;
        }
        travelling = true;
        worldMapRun.enter(level);
        getGameEngine().setLevelTime(level.getTime());
        getGameEngine().setToadHouseTreasure(level.getToadHouseTreasure());
        getGameEngine().setFortressLevel(worldMapRun.isFortress(level));
        getSoundPlayer().stopMusic();
        getSoundPlayer().play(LEVEL_START);
        fadingEngine().closeTheBorder(() -> getGameEngine().enqueue(() -> arriveInTheLevel(levelScene.get())));
    }

    /**
     * Clears the Level without playing it: the map fades out and comes back as after the Level's card was taken by
     * the map's player, with the power-up kept, so the clear effect and the brothers' march run as usual.
     */
    void onLevelCompletionRequested(final WorldMapLevelCompletionRequestedEvent event) {
        if (travelling || worldMapRun.isInLevel()) {
            return;
        }
        travelling = true;
        worldMapRun.enter(event.getLevel());
        final PlayerMode mode = worldMapRun.getMode();
        final PlayerIdentity identity = getGameEngine().getPlayerData().getIdentity();
        final PlayerIdentityType clearer = identity == null ? null : identity.getType();
        getSoundPlayer().stopMusic();
        fadingEngine().fadeOut(
            STANDARD,
            () -> getGameEngine().enqueue(() -> {
                detachTheMap();
                arriveOnTheMap(true, mode, clearer);
            })
        );
    }

    void returnToTheMap(final boolean cleared, final PlayerIdentityType clearer) {
        if (travelling || !worldMapRun.isInLevel()) {
            return;
        }
        travelling = true;
        final PlayerMode modeAtTheEnd = getGameEngine().getAllPlayers().getFirst().getMode();
        fadingEngine().fadeOut(
            STANDARD,
            () -> getGameEngine().enqueue(() -> {
                if (!cleared && !loseALife()) {
                    publish(new GameOverEvent());
                    return;
                }
                arriveOnTheMap(cleared, modeAtTheEnd, clearer);
            })
        );
    }

    /** @return whether the player had a life to lose; with none left the game is over */
    private boolean loseALife() {
        final PlayerData playerData = getGameEngine().getPlayerData();
        if (playerData.getLives() == 0) {
            return false;
        }
        playerData.addLives(-1);
        return true;
    }

    private void arriveInTheLevel(final LevelScene levelScene) {
        detachTheMap();
        runLevelScene(levelScene, new LevelRunStart(worldMapRun.getMode(), true));
        fadingEngine().fadeIn(STANDARD, () -> travelling = false);
    }

    /** Enters the spade game behind the closing border, as a level is entered. */
    private void enterTheSpadeGame(final Level level) {
        travelling = true;
        worldMapRun.enter(level);
        getSoundPlayer().stopMusic();
        getSoundPlayer().play(LEVEL_START);
        fadingEngine().closeTheBorder(() -> getGameEngine().enqueue(this::arriveInTheSpadeGame));
    }

    private void arriveInTheSpadeGame() {
        detachTheMap();
        leaveLevelScene();
        inTheSpadeGame = true;
        getGameEngine().buildSpadeGame(worldMapRun.getMode());
        fadingEngine().fadeIn(STANDARD, () -> travelling = false);
    }

    /**
     * Back to the map after the spade game, won or lost: the panel is cleared by the map's player, who keeps the
     * power-up they came in with.
     */
    void onSpadeGameEnded() {
        if (travelling || !inTheSpadeGame) {
            return;
        }
        travelling = true;
        final PlayerIdentity identity = getGameEngine().getPlayerData().getIdentity();
        final PlayerIdentityType clearer = identity == null ? null : identity.getType();
        fadingEngine().fadeOut(
            STANDARD,
            () -> getGameEngine().enqueue(() -> {
                inTheSpadeGame = false;
                arriveOnTheMap(true, worldMapRun.getMode(), clearer);
            })
        );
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
