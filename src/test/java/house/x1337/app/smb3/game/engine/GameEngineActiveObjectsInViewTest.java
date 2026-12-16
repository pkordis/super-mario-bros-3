package house.x1337.app.smb3.game.engine;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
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
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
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
 * A player arriving in a scene comes out of its portal while gameplay is halted, so the engine shows the active objects
 * in the view on the arrival's frame, once the camera is on the exit, without moving them. Built on an engine that is
 * never started, with the tile rendering left out and the grids and spawners mocked.
 */
class GameEngineActiveObjectsInViewTest {
    private final float oneTick = Math.nextUp((float) SIMULATION_DT);
    private final FadingEngine fadingEngine = new FadingEngine();
    private final LevelScenePlayer player = mock(LevelScenePlayer.class);
    private final MotionManager motionManager = mock(MotionManager.class);
    private final CameraState cameraState = mock(CameraState.class);
    private final ActiveObjectGrid<ActiveLevelObject> activeObjectGrid = mock();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private GameEngine gameEngine;

    @BeforeEach
    void prepare() {
        final MotionManager.Registry registry = mock(MotionManager.Registry.class);
        doReturn(List.of(motionManager)).when(registry).getAll();
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == MotionManager.Registry.class) {
                return registry;
            }
            if (type == FadingEngine.class) {
                return fadingEngine;
            }
            if (type == LevelScenePlayer.class) {
                return player;
            }
            if (type == GameSettingsService.class) {
                return new GameSettingsService(mock(GameSettingsRepository.class));
            }
            return mock(type);
        });
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(32, 12));
        when(levelScene.toCollisionGrid(any())).thenReturn(mock(StaticEnvironmentCollisionGrid.class));
        when(levelScene.toActiveObjectGrid(any())).thenReturn(activeObjectGrid);

        gameEngine = spy(new GameEngine(cameraState, new PlayerData()));
        doNothing().when(gameEngine).renderLevelTiles(any());
        gameEngine.setLevelScene(levelScene);
        gameEngine.buildLevel();
        clearInvocations(motionManager, cameraState, activeObjectGrid);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("On an arrival's frame the objects in view are spawned and drawn once the camera is placed")
    void anArrivalShowsTheObjectsInViewAfterTheCamera() {
        // Prepare - the arrival: the screen starts fading in and the engine is asked to show the objects
        fadingEngine.fadeIn(STANDARD, null);
        gameEngine.showActiveObjectsInViewThisFrame();

        // Execute
        gameEngine.simpleUpdate(oneTick);

        // Verify
        final InOrder inOrder = inOrder(cameraState, activeObjectGrid, gameEngine.getObjectSpawner(),
            gameEngine.getLevelCompletion(), motionManager);
        inOrder.verify(cameraState).placeOnTarget();
        inOrder.verify(activeObjectGrid).spawnEnemiesInView();
        inOrder.verify(gameEngine.getObjectSpawner()).spawnPlacementsInView();
        inOrder.verify(gameEngine.getLevelCompletion()).spawnCardComingIntoView();
        inOrder.verify(motionManager).bringSpawnedIntoScene();
        verify(motionManager, never()).update();
        verify(activeObjectGrid, never()).spawnEnemiesComingIntoView();
    }

    @Test
    @DisplayName("The objects in view are shown on the arrival's frame only")
    void theObjectsAreShownOnce() {
        // Prepare
        fadingEngine.fadeIn(STANDARD, null);
        gameEngine.showActiveObjectsInViewThisFrame();
        gameEngine.simpleUpdate(oneTick);
        clearInvocations(activeObjectGrid, motionManager);

        // Execute
        gameEngine.simpleUpdate(oneTick);

        // Verify
        verify(activeObjectGrid, never()).spawnEnemiesInView();
        verify(motionManager, never()).bringSpawnedIntoScene();
    }

    @Test
    @DisplayName("Without an arrival a halted frame shows nothing new")
    void aHaltedFrameWithoutAnArrivalShowsNothing() {
        // Prepare
        fadingEngine.fadeIn(STANDARD, null);

        // Execute
        gameEngine.simpleUpdate(oneTick);

        // Verify
        verify(activeObjectGrid, never()).spawnEnemiesInView();
        verify(motionManager, never()).bringSpawnedIntoScene();
    }
}
