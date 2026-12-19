package house.x1337.app.smb3.ui.editor.map.tester;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelRunStart;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.game.map.run.ClearedPanel;
import house.x1337.app.smb3.game.map.run.WorldMapClearEffect;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.map.run.WorldMapScene;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.event.GameOverEvent;
import house.x1337.app.smb3.model.event.LevelCompletedEvent;
import house.x1337.app.smb3.model.event.WorldMapLevelCompletionRequestedEvent;
import house.x1337.app.smb3.model.event.WorldMapLevelEntryRequestedEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tester.DebuggerPanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.pane.MiddlePane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.LUIGI;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.SoundEffect.LEVEL_START;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_SPADE_PANEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The round trip from the map into a Level's scene and back: entering closes the border and fades into the scene with
 * the player's power-up, and finishing or dying fades back to the map, the card's taker kept as the Level's clearer.
 * A death costs a life once the screen is black, and a death with none left is the game over, which closes the tester.
 * A missing scene, and R on the map, do nothing.
 */
class WorldMapTesterSessionTest {
    private static final Coordinates LEVEL_CELL = of(4, 2);
    private static final Coordinates TOAD_HOUSE_CELL = of(6, 2);
    private static final Coordinates SPADE_CELL = of(1, 2);
    private static final int FADE_TICKS = 60;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final FadingEngine fadingEngine = new FadingEngine();
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);
    private final LevelScene levelScene = mock(LevelScene.class);
    private final Player player = mock(Player.class);
    private final PlayerData playerData = new PlayerData();
    private final GameEventBus gameEventBus = mock(GameEventBus.class);
    private final Node rootNode = new Node("Root");
    private final Level level = Level.builder()
        .id("level-1")
        .anchor(TILE)
        .cell(LEVEL_CELL)
        .number(1)
        .levelSceneId("scene-1")
        .build();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapRun run;
    private WorldMapTesterSession session;

    @BeforeEach
    void prepare() {
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(GameEventBus.class)).thenReturn(gameEventBus);
        when(gameEngine.getPlayerData()).thenReturn(playerData);
        when(gameEngine.getFadingEngine()).thenReturn(fadingEngine);
        when(gameEngine.getRootNode()).thenReturn(rootNode);
        when(gameEngine.getAllPlayers()).thenReturn(List.of(player));
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(gameEngine).enqueue(any(Runnable.class));
        when(levelSceneService.findById(anyString())).thenReturn(Optional.empty());
        when(levelSceneService.findById("scene-1")).thenReturn(Optional.of(levelScene));
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        when(mockTab.toWorldMap()).thenReturn(mapWithALevelTile());
        when(mockTab.getLevels()).thenReturn(List.of(level));
        when(mockTab.findStartTileCells()).thenReturn(List.of(of(2, 2)));
        run = new WorldMapRun(mockTab, List.of());
        session = new WorldMapTesterSession(
            gameEngine,
            mock(DebuggerPanel.class),
            mock(LevelSceneTabs.class),
            mock(MiddlePane.class),
            run,
            levelSceneService
        );
        rootNode.attachChild(new Node(WorldMapScene.NODE_NAME));
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Entering a Level plays its sound, closes the border, then runs its scene with the player's power-up")
    void enteringALevelRunsItsScene() {
        // Execute
        session.onLevelEntryRequested(new WorldMapLevelEntryRequestedEvent(level));
        runTheFades();

        // Verify
        verify(soundPlayer).stopMusic();
        verify(soundPlayer).play(LEVEL_START);
        verify(gameEngine).setLevelScene(levelScene);
        verify(gameEngine).buildLevel(new LevelRunStart(SHRUNK, true));
        verify(gameEngine).setLevelTime(level.getTime());
        verify(gameEngine).setToadHouseTreasure(level.getToadHouseTreasure());
        assertThat(run.isInLevel()).isTrue();
        assertThat(rootNode.getChild(WorldMapScene.NODE_NAME)).as("The map is taken down").isNull();
        assertThat(fadingEngine.isHaltingGameplay()).as("Faded back in").isFalse();
    }

    @Test
    @DisplayName("Finishing the level comes back to the map with the Level cleared and the power-up kept")
    void finishingComesBackCleared() {
        // Prepare
        enterTheLevel();
        when(player.getMode()).thenReturn(NORMAL);

        // Execute
        session.onLevelCompleted();
        runTheFades();

        // Verify
        verify(gameEngine).buildWorldMap();
        assertThat(run.isInLevel()).isFalse();
        assertThat(run.blocksPassage(LEVEL_CELL)).isFalse();
        assertThat(run.getMode()).isEqualTo(NORMAL);
        assertThat(run.getWalk().cell()).as("Where the player stood").isEqualTo(of(2, 2));
    }

    @Test
    @DisplayName("The player who took the card is the one the Level's panel flips over to")
    void theCollectorClearsThePanel() {
        // Prepare
        enterTheLevel();
        when(player.getMode()).thenReturn(NORMAL);

        // Execute
        session.onLevelCompleted(new LevelCompletedEvent(LUIGI));
        runTheFades();

        // Verify
        assertThat(run.getClearEffect())
            .map(WorldMapClearEffect::getClearedPanel)
            .contains(new ClearedPanel(LUIGI));
    }

    @Test
    @DisplayName("Dying comes back to the map small, with the Level still to clear")
    void dyingComesBackSmall() {
        // Prepare
        enterTheLevel();
        when(player.getMode()).thenReturn(NORMAL);

        // Execute
        session.onPlayerDied();
        runTheFades();

        // Verify
        verify(gameEngine).buildWorldMap();
        assertThat(run.blocksPassage(LEVEL_CELL)).isTrue();
        assertThat(run.getMode()).isEqualTo(SHRUNK);
    }

    @Test
    @DisplayName("A death costs a life once the level has faded out, so the level shows N and the map N - 1")
    void dyingCostsALife() {
        // Prepare
        enterTheLevel();
        playerData.setLives(4);

        // Execute
        session.onPlayerDied();
        final int livesWhileFading = playerData.getLives();
        runTheFades();

        // Verify
        assertThat(livesWhileFading).isEqualTo(4);
        assertThat(playerData.getLives()).isEqualTo(3);
        verify(gameEngine).buildWorldMap();
        verify(gameEventBus, never()).publish(isA(GameOverEvent.class));
    }

    @Test
    @DisplayName("Dying with one life left comes back with none, and the game goes on")
    void dyingOnTheLastLife() {
        // Prepare
        enterTheLevel();
        playerData.setLives(1);

        // Execute
        session.onPlayerDied();
        runTheFades();

        // Verify
        assertThat(playerData.getLives()).isZero();
        verify(gameEngine).buildWorldMap();
    }

    @Test
    @DisplayName("Dying with no lives left is the game over: no map is built")
    void dyingWithNoLivesLeftIsTheGameOver() {
        // Prepare
        enterTheLevel();
        playerData.setLives(0);

        // Execute
        session.onPlayerDied();
        runTheFades();

        // Verify
        verify(gameEventBus).publish(isA(GameOverEvent.class));
        verify(gameEngine, never()).buildWorldMap();
        assertThat(playerData.getLives()).isZero();
    }

    @Test
    @DisplayName("Finishing a level costs no life")
    void finishingCostsNoLife() {
        // Prepare
        enterTheLevel();
        playerData.setLives(2);
        when(player.getMode()).thenReturn(NORMAL);

        // Execute
        session.onLevelCompleted();
        runTheFades();

        // Verify
        assertThat(playerData.getLives()).isEqualTo(2);
    }

    @Test
    @DisplayName("The game over closes the tester")
    void theGameOverClosesTheTester() {
        // Execute
        session.onGameOver();

        // Verify
        verify(gameEngine).stop();
    }
    @Test
    @DisplayName("A Toad House enters the Toad House scene, whichever scene its Level holds")
    void aToadHouseEntersTheToadHouseScene() {
        // Prepare
        final LevelScene toadHouse = mock(LevelScene.class);
        when(levelSceneService.findToadHouse()).thenReturn(Optional.of(toadHouse));
        final Level house = level.toBuilder().id("house").cell(TOAD_HOUSE_CELL).number(0).build();

        // Execute
        session.onLevelEntryRequested(new WorldMapLevelEntryRequestedEvent(house));
        runTheFades();

        // Verify
        verify(gameEngine).setLevelScene(toadHouse);
        verify(levelSceneService, never()).findById("scene-1");
    }

    @Test
    @DisplayName("A Level whose scene is gone is not entered")
    void aMissingSceneDoesNothing() {
        // Prepare
        final Level orphan = level.toBuilder().levelSceneId("deleted").build();

        // Execute
        session.onLevelEntryRequested(new WorldMapLevelEntryRequestedEvent(orphan));
        runTheFades();

        // Verify
        verify(soundPlayer, never()).play(LEVEL_START);
        verify(gameEngine, never()).buildLevel(any());
        assertThat(run.isInLevel()).isFalse();
    }

    @Test
    @DisplayName("R on the map does nothing, and nothing brings the map back while it shows")
    void theMapIgnoresRestartsAndLevelEnds() {
        // Execute
        session.requestLevelSceneRestart();
        session.onLevelCompleted();
        runTheFades();

        // Verify
        verify(gameEngine, never()).enqueue(any(Runnable.class));
        verify(gameEngine, never()).buildWorldMap();
    }

    @Test
    @DisplayName("Completing a Level from the map clears it for the map's player, power-up kept, without running it")
    void completingFromTheMapClearsTheLevel() {
        // Prepare
        final PlayerIdentity identity = mock(PlayerIdentity.class);
        when(identity.getType()).thenReturn(LUIGI);
        final PlayerData playerData = new PlayerData();
        playerData.setIdentity(identity);
        when(gameEngine.getPlayerData()).thenReturn(playerData);
        ReflectionTestUtils.setField(run, "mode", NORMAL);

        // Execute
        session.onLevelCompletionRequested(new WorldMapLevelCompletionRequestedEvent(level));
        runTheFades();

        // Verify
        verify(soundPlayer).stopMusic();
        verify(gameEngine, never()).buildLevel(any());
        verify(gameEngine).buildWorldMap();
        assertThat(run.isInLevel()).isFalse();
        assertThat(run.isCleared(level)).isTrue();
        assertThat(run.getMode()).isEqualTo(NORMAL);
        assertThat(run.getClearEffect())
            .map(WorldMapClearEffect::getClearedPanel)
            .contains(new ClearedPanel(LUIGI));
        assertThat(rootNode.getChild(WorldMapScene.NODE_NAME)).as("The old map is taken down").isNull();
        assertThat(fadingEngine.isHaltingGameplay()).as("Faded back in").isFalse();
    }

    @Test
    @DisplayName("A completion asked for from inside a level does nothing")
    void completingFromInsideALevelDoesNothing() {
        // Prepare
        enterTheLevel();

        // Execute
        session.onLevelCompletionRequested(new WorldMapLevelCompletionRequestedEvent(level));
        runTheFades();

        // Verify
        verify(gameEngine, never()).buildWorldMap();
        assertThat(run.isInLevel()).isTrue();
    }

    @Test
    @DisplayName("A spade panel closes the border into the spade game, whose end fades back to the map, cleared")
    void aSpadePanelPlaysTheSpadeGame() {
        // Prepare
        final Level spade = run.findLevelAt(SPADE_CELL).orElseThrow();

        // Execute
        session.onLevelEntryRequested(new WorldMapLevelEntryRequestedEvent(spade));
        runTheFades();
        session.requestLevelSceneRestart();
        session.onSpadeGameEnded();
        runTheFades();

        // Verify
        verify(soundPlayer).play(LEVEL_START);
        verify(gameEngine).buildSpadeGame(run.getMode());
        verify(gameEngine, never()).buildLevel(any());
        verify(gameEngine).buildWorldMap();
        assertThat(run.isCleared(spade)).isTrue();
        assertThat(run.isInLevel()).isFalse();
    }
    @Test
    @DisplayName("The tester tab is titled World Map Tester")
    void theTesterTitle() {
        // Execute & Verify
        assertThat(session.getTesterTitle()).isEqualTo("World Map Tester");
    }

    private void enterTheLevel() {
        session.onLevelEntryRequested(new WorldMapLevelEntryRequestedEvent(level));
        runTheFades();
    }

    private void runTheFades() {
        for (int tick = 0; tick < FADE_TICKS * 2; tick++) {
            fadingEngine.tick();
        }
    }

    private WorldMap mapWithALevelTile() {
        final Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final Tile[][] tiles = new Tile[5][8];
            for (final Tile[] row : tiles) {
                Arrays.fill(row, NULL_TILE);
            }
            layers.put(
                type,
                WorldMapLayer.builder().type(type).tiles(tiles).enemyPlacements(new ArrayList<>()).build()
            );
        }
        layers.get(PATHS_AND_LEVELS).getTiles()[LEVEL_CELL.y()][LEVEL_CELL.x()] = Tile.builder()
            .id(2001)
            .type(MAP_LEVEL)
            .build();
        layers.get(PATHS_AND_LEVELS).getTiles()[TOAD_HOUSE_CELL.y()][TOAD_HOUSE_CELL.x()] = Tile.builder()
            .id(2002)
            .type(MAP_TOAD_HOUSE)
            .build();
        layers.get(PATHS_AND_LEVELS).getTiles()[SPADE_CELL.y()][SPADE_CELL.x()] = Tile.builder()
            .id(2003)
            .type(MAP_SPADE_PANEL)
            .build();
        return WorldMap.builder().dimensions(new WorldMapDimensions(8, 5)).layers(layers).build();
    }
}
