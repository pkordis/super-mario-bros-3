package house.x1337.app.smb3.game.player.level;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.area.MovingAreaRuntime;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A player standing under a moving ceiling: rows 0 to 3 of a 16 x 12 scene, solid, over a floor on row 11 (top at
 * Y 176). The ceiling's bottom starts at Y 64.
 */
class PlayerUnderTheMovingAreaTest {
    private static final int ROWS = 12;
    private static final int COLUMNS = 16;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private StaticEnvironmentCollisionGrid grid;
    private MovingAreaRuntime movingAreaRuntime;

    @BeforeEach
    void prepare() {
        final LevelObject solid = mock(LevelObject.class);
        when(solid.isCollidable()).thenReturn(true);
        final LevelObject[][] objects = new LevelObject[ROWS][COLUMNS];
        final LevelObject[][] underlay = new LevelObject[ROWS][COLUMNS];
        for (int row = 0; row < ROWS; row++) {
            Arrays.fill(underlay[row], EMPTY_LEVEL_OBJECT);
            Arrays.fill(objects[row], row <= 3 || row == 11 ? solid : EMPTY_LEVEL_OBJECT);
        }
        final LevelScene levelScene = mock(LevelScene.class);
        final MovingArea movingArea = MovingArea.builder().upperLeft(of(0, 0)).lowerRight(of(COLUMNS - 1, 3)).build();
        when(levelScene.getMovingArea()).thenReturn(movingArea);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(mock(CameraState.class));
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        when(gameEngine.getAllPlayers()).thenReturn(List.of());
        when(gameEngine.getSoundPlayer()).thenReturn(mock(SoundPlayer.class));
        grid = new StaticEnvironmentCollisionGrid(gameEngine, new PowerSwitchTimeWindow());
        grid.setObjects(objects);
        grid.setUnderlayObjects(underlay);
        grid.setDimensions(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getCollisionGrid()).thenReturn(grid);
        movingAreaRuntime = new MovingAreaRuntime(gameEngine);
        movingAreaRuntime.init();
        grid.setMovingAreaRuntime(movingAreaRuntime);
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Once the area is down past a standing player's head probe, the player is in low clearance")
    void theAreaMakesALowClearance() {
        // Prepare
        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(SHRUNK);
        player.getPosition().setX(40);
        player.getPosition().setY(176 - 32);
        player.getRuntimeState().setTo(STILL);
        final boolean before = player.isLowClearance(grid, 20);

        // Execute
        while (movingAreaRuntime.getOffset() < 101) {
            movingAreaRuntime.tick();
        }

        // Verify
        assertThat(before).isFalse();
        assertThat(player.isLowClearance(grid, 20))
            .as("The ceiling's bottom, at Y 165, is past the probe at Y 164")
            .isTrue();
    }
}
