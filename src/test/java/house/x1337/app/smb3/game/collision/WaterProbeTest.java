package house.x1337.app.smb3.game.collision;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.water.WaterLevelObject;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.WaterProbe.OPEN;
import static house.x1337.app.smb3.enumeration.WaterProbe.SOLID;
import static house.x1337.app.smb3.enumeration.WaterProbe.WATER;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** What a point of the level is to a swimmer. */
class WaterProbeTest {
    @Test
    @DisplayName("A water tile is water, ground is solid before it, and the rest and outside the level are open")
    void probes() {
        // Prepare
        final GameEngine gameEngine = mock(GameEngine.class);
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(4, 4));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        final LevelObject ground = mock(LevelObject.class);
        when(ground.isCollidable()).thenReturn(true);
        final LevelObject[][] objects = new LevelObject[4][4];
        for (final LevelObject[] row : objects) {
            Arrays.fill(row, EMPTY_LEVEL_OBJECT);
        }
        objects[2][1] = new WaterLevelObject(gameEngine, of(1, 2));
        objects[3][1] = ground;
        final StaticEnvironmentCollisionGrid grid = new StaticEnvironmentCollisionGrid(
            gameEngine,
            new PowerSwitchTimeWindow()
        );
        grid.setObjects(objects);
        grid.setDimensions(new LevelSceneDimensions(4, 4));

        // Execute & Verify
        assertThat(grid.probeWater(20.5, 40.0)).isEqualTo(WATER);
        assertThat(grid.probeWater(20.5, 50.0)).isEqualTo(SOLID);
        assertThat(grid.probeWater(5.0, 40.0)).isEqualTo(OPEN);
        assertThat(grid.probeWater(-1.0, 40.0)).isEqualTo(OPEN);
    }
}
