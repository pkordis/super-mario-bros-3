package house.x1337.app.smb3.game.collision;

import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SWIMMING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.DOWN;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A swimmer whose head rises into a block strikes it from below, as a jumping player does. */
class CollisionGridSwimBumpTest {
    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private final PlayerOrientation orientation = new PlayerOrientation(RIGHT, DOWN);
    private final LevelObject block = mock(LevelObject.class);

    @Test
    @DisplayName("A swimmer rising into a block strikes it from below")
    void aRisingSwimmerStrikesTheBlock() {
        // Prepare
        // The head probe at y + 6: y = 74 puts it at 80, row 5; x = 36 puts both probes in column 2
        final LevelScenePlayer player = swimmer(-2);
        final StaticEnvironmentCollisionGrid grid = gridWithBlockAt(5, 2);

        // Execute
        player.trackVerticalOrientation();
        grid.handleCollision(player, false);

        // Verify
        verify(block).onCollisionFromBelow(player);
    }

    @Test
    @DisplayName("A sinking swimmer does not strike the block above")
    void aSinkingSwimmerDoesNotStrikeTheBlock() {
        // Prepare
        final LevelScenePlayer player = swimmer(0.5);
        final StaticEnvironmentCollisionGrid grid = gridWithBlockAt(5, 2);

        // Execute
        player.trackVerticalOrientation();
        grid.handleCollision(player, false);

        // Verify
        verify(block, never()).onCollisionFromBelow(player);
    }

    private LevelScenePlayer swimmer(final double dy) {
        position.setX(36);
        position.setY(74);
        position.setDY(dy);
        runtimeState.setInWater(true);
        runtimeState.setTo(SWIMMING);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getOrientation()).thenReturn(orientation);
        when(player.isLarge()).thenReturn(true);
        doCallRealMethod().when(player).trackVerticalOrientation();
        return player;
    }

    private StaticEnvironmentCollisionGrid gridWithBlockAt(final int row, final int column) {
        when(block.isCollidable()).thenReturn(true);
        final LevelObject[][] objects = emptyGrid();
        objects[row][column] = block;
        final StaticEnvironmentCollisionGrid grid = new StaticEnvironmentCollisionGrid(
            null,
            new PowerSwitchTimeWindow()
        );
        grid.setObjects(objects);
        grid.setUnderlayObjects(emptyGrid());
        grid.setDimensions(new LevelSceneDimensions(8, 8));
        return grid;
    }

    private LevelObject[][] emptyGrid() {
        final LevelObject[][] objects = new LevelObject[8][8];
        for (final LevelObject[] row : objects) {
            Arrays.fill(row, EMPTY_LEVEL_OBJECT);
        }
        return objects;
    }
}
