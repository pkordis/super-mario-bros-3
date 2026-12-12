package house.x1337.app.smb3.game.collision;

import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The player running or jumping into a wall strikes the tile the in-front probes found, upper probe first. A tile
 * that reacts takes the strike, and the lower probe's tile is left alone that tick.
 */
class CollisionGridSideStrikeTest {
    private static final int SIZE = 8;
    private static final int WALL_COLUMN = 3;
    private static final int UPPER_ROW = 2;
    private static final int LOWER_ROW = 3;

    @Test
    @DisplayName("Walking right into a wall strikes the tile the upper in-front probe is in")
    void walkingRightStrikesTheUpperTile() {
        // Prepare
        final LevelObject upper = wall(true);
        final LevelObject lower = wall(true);
        final LevelScenePlayer player = largePlayer(36, 2.0);
        final StaticEnvironmentCollisionGrid grid = gridWith(upper, lower);

        // Execute
        grid.handleCollision(player, false);

        // Verify
        verify(upper).onCollisionFromTheSide(player);
        verify(lower, never()).onCollisionFromTheSide(any());
        assertThat(grid.getBumpProbeY()).as("The upper probe's height").isEqualTo(32 + 14);
    }

    @Test
    @DisplayName("Walking left into a wall strikes it too, through the probes on the player's left")
    void walkingLeftStrikesTheWall() {
        // Prepare
        final LevelObject upper = wall(true);
        final LevelObject lower = wall(true);
        final LevelScenePlayer player = largePlayer(56, -2.0);
        final StaticEnvironmentCollisionGrid grid = gridWith(upper, lower);

        // Execute
        grid.handleCollision(player, false);

        // Verify
        verify(upper).onCollisionFromTheSide(player);
    }

    @Test
    @DisplayName("When the upper tile does not react, the lower one is struck")
    void anUnreactiveUpperTileLeavesItToTheLower() {
        // Prepare
        final LevelObject upper = wall(false);
        final LevelObject lower = wall(true);
        final LevelScenePlayer player = largePlayer(36, 2.0);
        final StaticEnvironmentCollisionGrid grid = gridWith(upper, lower);

        // Execute
        grid.handleCollision(player, false);

        // Verify
        verify(upper).onCollisionFromTheSide(player);
        verify(lower).onCollisionFromTheSide(player);
        assertThat(grid.getBumpProbeY()).as("The lower probe's height").isEqualTo(32 + 27);
    }

    @Test
    @DisplayName("Only a wall is struck: with nothing in front of the upper probe, the lower tile takes it")
    void onlyAWallIsStruck() {
        // Prepare
        final LevelObject lower = wall(true);
        final LevelScenePlayer player = largePlayer(36, 2.0);
        final StaticEnvironmentCollisionGrid grid = gridWith(EMPTY_LEVEL_OBJECT, lower);

        // Execute
        grid.handleCollision(player, false);

        // Verify
        verify(lower).onCollisionFromTheSide(player);
    }

    @Test
    @DisplayName("Nothing is struck while the walls are suppressed by low clearance")
    void nothingIsStruckInLowClearance() {
        // Prepare
        final LevelObject upper = wall(true);
        final LevelObject lower = wall(true);
        final LevelScenePlayer player = largePlayer(36, 2.0);
        final StaticEnvironmentCollisionGrid grid = gridWith(upper, lower);

        // Execute
        grid.handleCollision(player, true);

        // Verify
        verify(upper, never()).onCollisionFromTheSide(any());
        verify(lower, never()).onCollisionFromTheSide(any());
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private LevelObject wall(final boolean reacts) {
        final LevelObject wall = mock(LevelObject.class);
        when(wall.isCollidable()).thenReturn(true);
        when(wall.onCollisionFromTheSide(any())).thenReturn(reacts);
        return wall;
    }

    private StaticEnvironmentCollisionGrid gridWith(final LevelObject upper, final LevelObject lower) {
        final LevelObject[][] objects = emptyGrid();
        objects[UPPER_ROW][WALL_COLUMN] = upper;
        objects[LOWER_ROW][WALL_COLUMN] = lower;
        final StaticEnvironmentCollisionGrid grid = new StaticEnvironmentCollisionGrid(
            null,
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

    /**
     * A big player rising beside the wall column: their upper in-front probe (14 px down) is in row 2, their lower one
     * (27 px down) in row 3.
     */
    private LevelScenePlayer largePlayer(final double x, final double dx) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(x);
        position.setY(32);
        position.setDX(dx);
        position.setDY(-2);
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setTo(JUMPING);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.isLarge()).thenReturn(true);
        return player;
    }
}
