package house.x1337.app.smb3.game.player.level;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.camera.LevelSceneVerticalScroll;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** A frozen player is only drawn: its place, its speed and its pose wait for the freeze to end. */
class PlayerFrozenTest {
    private GameEngine gameEngine;
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(16, 20));
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(mock(CameraState.class));
        when(gameEngine.getFadingEngine()).thenReturn(new FadingEngine());
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
        when(collisionGrid.getPowerSwitchTimeWindow()).thenReturn(new PowerSwitchTimeWindow());
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == LevelSceneVerticalScroll.class) {
                return new LevelSceneVerticalScroll(levelScene);
            }
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("While the scene fades in the player waits in the same way, its place and speed kept")
    void thePlayerWaitsForTheFadeIn() {
        // Prepare
        when(gameEngine.isLevelSceneFadingIn()).thenReturn(true);
        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(NORMAL);
        final PlayerPosition position = player.getPosition();
        position.setX(100);
        position.setDX(1.5);

        // Execute
        for (int tick = 0; tick < 10; tick++) {
            player.updateFrame();
        }

        // Verify
        assertThat(position.getX()).isCloseTo(100, within(1e-9));
        assertThat(position.getDX()).isCloseTo(1.5, within(1e-9));
    }

    @Test
    @DisplayName("A frozen player walking right keeps its place and its speed, tick after tick")
    void aFrozenPlayerStaysPut() {
        // Prepare
        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(NORMAL);
        final PlayerPosition position = player.getPosition();
        position.setX(100);
        position.setY(50);
        position.setDX(1.5);
        player.setFrozen(true);

        // Execute
        for (int tick = 0; tick < 10; tick++) {
            player.updateFrame();
        }

        // Verify
        assertThat(position.getX()).isCloseTo(100, within(1e-9));
        assertThat(position.getY()).isCloseTo(50, within(1e-9));
        assertThat(position.getDX()).as("The speed waits for the freeze to end").isCloseTo(1.5, within(1e-9));
        assertThat(position.getPrevX()).as("Drawn where it stands").isCloseTo(100, within(1e-9));
    }
}
