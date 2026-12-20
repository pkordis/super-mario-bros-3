package house.x1337.app.smb3.game.object.level.lava;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.LAVA;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.TileType.Category.NON_COLLIDING;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Lava lets the player sink in, and kills the player who touches it, at its surface or below. */
class LavaLevelObjectTest {
    private static final int SIZE = 8;
    private static final int SURFACE_ROW = 5;
    private static final int COLUMN = 3;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final LevelScenePlayer player = mock(LevelScenePlayer.class);

    @Test
    @DisplayName("Lava is not solid: it is painted on the static environment, and the grid lets everything through")
    void lavaIsNotSolid() {
        // Prepare
        final StaticEnvironmentCollisionGrid grid = gridWithLava();

        // Execute & Verify
        assertThat(TileType.LAVA.getCategory()).isEqualTo(NON_COLLIDING);
        assertThat(TileType.LAVA.getLevelSceneLayerOwningType()).isEqualTo(STATIC_ENVIRONMENT);
        assertThat(grid.getLevelObjectAt(of(COLUMN, SURFACE_ROW)).getType()).isEqualTo(LAVA);
        assertThat(grid.isGroundSolidTile(of(COLUMN, SURFACE_ROW))).isFalse();
        assertThat(grid.isWallOrCeilingSolidTile(of(COLUMN, SURFACE_ROW + 1))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {SURFACE_ROW, SURFACE_ROW + 1})
    @DisplayName("A player whose box reaches into a lava tile, at the surface or below, dies in the lava")
    void touchingLavaKills(final int row) {
        // Prepare
        final StaticEnvironmentCollisionGrid grid = gridWithLava();
        final double top = row * 16.0 - 12;
        playerIn(new AxisAlignedBoundingBox(COLUMN * 16.0 + 2, top, COLUMN * 16.0 + 14, top + 13));

        // Execute
        grid.tick();

        // Verify
        verify(player, atLeastOnce()).dieInLava();
    }

    @Test
    @DisplayName("A player just above the lava lives")
    void aPlayerAboveTheLavaLives() {
        // Prepare
        final StaticEnvironmentCollisionGrid grid = gridWithLava();
        final double surface = SURFACE_ROW * 16.0;
        playerIn(new AxisAlignedBoundingBox(COLUMN * 16.0 + 2, surface - 16, COLUMN * 16.0 + 14, surface));

        // Execute
        grid.tick();

        // Verify
        verify(player, never()).dieInLava();
    }

    private void playerIn(final AxisAlignedBoundingBox bounds) {
        when(player.getObjectCollisionBounds()).thenReturn(bounds);
        when(gameEngine.getAllPlayers()).thenReturn(List.<Player>of(player));
    }

    private StaticEnvironmentCollisionGrid gridWithLava() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(SIZE, SIZE));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        final LevelObject[][] objects = emptyGrid();
        for (int row = SURFACE_ROW; row < SIZE; row++) {
            objects[row][COLUMN] = new LavaLevelObject(gameEngine, of(COLUMN, row), row == SURFACE_ROW);
        }
        final StaticEnvironmentCollisionGrid grid = new StaticEnvironmentCollisionGrid(
            gameEngine,
            new PowerSwitchTimeWindow()
        );
        grid.setObjects(objects);
        grid.setUnderlayObjects(emptyGrid());
        grid.setDimensions(new LevelSceneDimensions(SIZE, SIZE));
        return grid;
    }

    private LevelObject[][] emptyGrid() {
        final LevelObject[][] objects = new LevelObject[SIZE][SIZE];
        for (final LevelObject[] row : objects) {
            Arrays.fill(row, EMPTY_LEVEL_OBJECT);
        }
        return objects;
    }
}
