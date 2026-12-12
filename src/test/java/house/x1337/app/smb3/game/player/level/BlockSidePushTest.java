package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A block bumped from the side pushes the player away from it at 1 px a tick, and its end can draw the player to the
 * edge of their tile column.
 */
class BlockSidePushTest {
    private static final double TOLERANCE = 1e-9;

    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();

    @ParameterizedTest
    @CsvSource({"LEFT, 3.5, -1.0", "RIGHT, -2.5, 1.0", "LEFT, 0, -1.0"})
    @DisplayName("The push replaces the horizontal speed, whatever it was, and leaves the rest alone")
    void thePushReplacesTheHorizontalSpeed(final BlockBounceDirection away, final double dx, final double pushed) {
        // Prepare
        position.setDX(dx);
        position.setDY(-1.5);
        runtimeState.setTo(JUMPING);
        final LevelScenePlayer player = player();

        // Execute
        player.pushOffBumpedBlockSide(away);

        // Verify
        assertThat(position.getDX()).isCloseTo(pushed, within(TOLERANCE));
        assertThat(position.getDY()).isCloseTo(-1.5, within(TOLERANCE));
        assertThat(runtimeState.getMovement()).isEqualTo(JUMPING);
    }

    @ParameterizedTest
    @CsvSource({"35.75, 32", "32, 32", "39.5, 32", "40, 47", "46.25, 47", "47, 47"})
    @DisplayName("From the left half of a tile column the player goes to its first pixel, from the right half its last")
    void theAlignmentFollowsTheHalf(final double x, final double aligned) {
        // Prepare
        position.setX(x);
        final LevelScenePlayer player = player();

        // Execute
        player.alignToTheTileEdge();

        // Verify
        assertThat(position.getX()).isCloseTo(aligned, within(TOLERANCE));
    }

    @Test
    @DisplayName("The alignment works left of the level's first column too")
    void theAlignmentWorksBelowZero() {
        // Prepare
        position.setX(-3);
        final LevelScenePlayer player = player();

        // Execute
        player.alignToTheTileEdge();

        // Verify
        assertThat(position.getX()).isCloseTo(-1, within(TOLERANCE));
    }

    private LevelScenePlayer player() {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        doCallRealMethod().when(player).pushOffBumpedBlockSide(any(BlockBounceDirection.class));
        doCallRealMethod().when(player).alignToTheTileEdge();
        return player;
    }
}
