package house.x1337.app.smb3.game.engine;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.engine.level.DefaultLevelScene;
import house.x1337.app.smb3.game.engine.level.LevelSceneContext;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.toadhouse.ToadHouseLevelScene;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.repository.GameSettingsRepository;
import house.x1337.app.smb3.service.GameSettingsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.util.List;

import static house.x1337.app.smb3.GameConstants.SIMULATION_DT;
import static house.x1337.app.smb3.enumeration.LevelSceneType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelSceneType.TOAD_HOUSE;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The engine hands what a kind of level scene adds to that scene's context: chosen by the scene's type, set up on
 * every build, ticked and updated with the scene, and torn down when the next build replaces it. Built on an engine
 * that is never started, with the tile rendering left out and the grids mocked.
 */
class GameEngineLevelSceneContextTest {
    private final float oneTick = Math.nextUp((float) SIMULATION_DT);
    private final FadingEngine fadingEngine = new FadingEngine();
    private final LevelScene levelScene = mock(LevelScene.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private GameEngine gameEngine;

    @BeforeEach
    void prepare() {
        final MotionManager.Registry registry = mock(MotionManager.Registry.class);
        doReturn(List.of()).when(registry).getAll();
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == MotionManager.Registry.class) {
                return registry;
            }
            if (type == FadingEngine.class) {
                return fadingEngine;
            }
            if (type == LevelScenePlayer.class) {
                return mock(LevelScenePlayer.class);
            }
            if (type == GameSettingsService.class) {
                return new GameSettingsService(mock(GameSettingsRepository.class));
            }
            return mock(type);
        });
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(32, 12));
        when(levelScene.toCollisionGrid(any())).thenReturn(mock(StaticEnvironmentCollisionGrid.class));
        final ActiveObjectGrid<ActiveLevelObject> activeObjectGrid = mock();
        when(levelScene.toActiveObjectGrid(any())).thenReturn(activeObjectGrid);

        gameEngine = spy(new GameEngine(mock(CameraState.class), new PlayerData()));
        doNothing().when(gameEngine).renderLevelTiles(any());
        gameEngine.setLevelScene(levelScene);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A Toad House scene runs as a Toad House level scene and any other scene as a default one")
    void theSceneTypeChoosesTheContext() {
        // Execute
        when(levelScene.getType()).thenReturn(TOAD_HOUSE);
        final LevelSceneContext toadHouse = gameEngine.createLevelSceneContext();
        when(levelScene.getType()).thenReturn(DEFAULT);
        final LevelSceneContext standard = gameEngine.createLevelSceneContext();

        // Verify
        assertThat(toadHouse).isInstanceOf(ToadHouseLevelScene.class);
        assertThat(standard).isInstanceOf(DefaultLevelScene.class);
    }

    @Test
    @DisplayName("Every build sets the scene's context up once the grids are built, and tears down the one it replaces")
    void everyBuildReplacesTheContext() {
        // Prepare
        final LevelSceneContext first = mock(LevelSceneContext.class);
        final LevelSceneContext second = mock(LevelSceneContext.class);
        doReturn(first, second).when(gameEngine).createLevelSceneContext();

        // Execute
        gameEngine.buildLevel();
        gameEngine.buildLevel();

        // Verify
        final InOrder order = inOrder(gameEngine, first, second);
        order.verify(gameEngine).setupLevel(levelScene);
        order.verify(first).setUp();
        order.verify(gameEngine).setupLevel(levelScene);
        order.verify(first).tearDown();
        order.verify(second).setUp();
        assertThat(gameEngine.getLevelSceneContext()).isSameAs(second);
    }

    @Test
    @DisplayName("A running frame ticks the context and its gameplay, then updates it once the camera is placed")
    void aRunningFrameTicksAndUpdatesTheContext() {
        // Prepare
        final LevelSceneContext context = buildWithMockedContext();

        // Execute
        gameEngine.simpleUpdate(oneTick);

        // Verify
        final InOrder order = inOrder(context, gameEngine.getCameraState());
        order.verify(context).tick();
        order.verify(context).tickGameplay();
        order.verify(gameEngine.getCameraState()).placeOnTarget();
        order.verify(context).update();
    }

    @Test
    @DisplayName("A halted frame still ticks and updates the context, but leaves its gameplay out")
    void aHaltedFrameLeavesTheGameplayOut() {
        // Prepare
        final LevelSceneContext context = buildWithMockedContext();
        fadingEngine.fadeOut(STANDARD, null);

        // Execute
        gameEngine.simpleUpdate(oneTick);

        // Verify
        verify(context).tick();
        verify(context, never()).tickGameplay();
        verify(context).update();
    }

    @Test
    @DisplayName("A context halting gameplay halts the whole engine")
    void aHaltingContextHaltsTheEngine() {
        // Prepare
        final LevelSceneContext context = buildWithMockedContext();
        when(context.isHaltingGameplay()).thenReturn(true);

        // Execute
        final boolean halted = gameEngine.isGameplayHalted();

        // Verify
        assertThat(halted).isTrue();
    }

    private LevelSceneContext buildWithMockedContext() {
        final LevelSceneContext context = mock(LevelSceneContext.class);
        doReturn(context).when(gameEngine).createLevelSceneContext();
        gameEngine.buildLevel();
        return context;
    }
}
