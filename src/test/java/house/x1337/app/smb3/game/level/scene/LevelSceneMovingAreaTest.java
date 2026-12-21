package house.x1337.app.smb3.game.level.scene;

import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.area.MovingAreaRuntime;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The scene owns its moving area while it runs: it starts it on the collision grid and moves it every tick. */
class LevelSceneMovingAreaTest {
    private final LevelScene levelScene = mock(LevelScene.class);
    private final LevelSceneVibration vibration = mock(LevelSceneVibration.class);
    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);

    @BeforeEach
    void prepare() {
        when(levelScene.getLevelSceneVibration()).thenReturn(vibration);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(16, 12));
        doCallRealMethod().when(levelScene).tick();
        doCallRealMethod().when(levelScene).startTheMovingArea(any(), any());
    }

    @Test
    @DisplayName("A tick moves the scene's moving area, then shakes the scene")
    void aTickMovesTheMovingArea() {
        // Prepare
        final MovingAreaRuntime movingArea = mock(MovingAreaRuntime.class);
        when(levelScene.getMovingAreaRuntime()).thenReturn(movingArea);

        // Execute
        levelScene.tick();

        // Verify
        final var order = inOrder(movingArea, vibration);
        order.verify(movingArea).tick();
        order.verify(vibration).tick();
    }

    @Test
    @DisplayName("A scene without a moving area, or with one that does not fit it, runs none")
    void noMovingAreaRunsWithoutOne() {
        // Prepare
        final MovingArea outside = MovingArea.builder().upperLeft(of(10, 0)).lowerRight(of(20, 3)).build();
        final LevelScene withOneOutside = mock(LevelScene.class);
        when(withOneOutside.getMovingArea()).thenReturn(outside);
        when(withOneOutside.getDimensions()).thenReturn(new LevelSceneDimensions(16, 12));
        doCallRealMethod().when(withOneOutside).startTheMovingArea(any(), any());

        // Execute
        levelScene.startTheMovingArea(mock(GameEngine.class), collisionGrid);
        withOneOutside.startTheMovingArea(mock(GameEngine.class), collisionGrid);

        // Verify
        verify(levelScene).setMovingAreaRuntime(null);
        verify(withOneOutside).setMovingAreaRuntime(null);
        verify(collisionGrid, times(2)).setMovingAreaRuntime(null);
    }
}
