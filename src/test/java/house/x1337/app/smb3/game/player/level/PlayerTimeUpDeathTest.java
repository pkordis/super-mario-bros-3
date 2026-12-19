package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static house.x1337.app.smb3.GameConstants.PLAYER_DEATH_RISE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.PLAYER_TIME_UP_DEATH_PAUSE_TICKS;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.THROE;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.TIME_UP;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The time-up death: whatever the suit, the player turns small at once, holds still for 80 ticks instead of 48 and
 * then rises and falls as in the throe. What follows the fall is {@code TimeUpTest}'s.
 */
class PlayerTimeUpDeathTest {
    private static final double TOLERANCE = 1e-9;

    @ParameterizedTest
    @EnumSource(value = PlayerMode.class, names = {"NORMAL", "FIRE", "RACCOON", "TANOOKI"})
    @DisplayName("A player of any large suit turns small at once, with no power-down, and dies by time-up")
    void everySuitTurnsSmallAtOnce(final PlayerMode mode) {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final LevelScenePlayer player = playerIn(mode, runtimeState, positionWithVelocity(2.0, 1.0));

        // Execute
        player.dieByTimeUp();

        // Verify
        verify(player).setMode(SHRUNK);
        assertThat(runtimeState.isTransitioning()).as("No power-down transition").isFalse();
        assertThat(runtimeState.getDeathKind()).isEqualTo(TIME_UP);
        verify(player).announceDeath(TIME_UP);
    }

    @Test
    @DisplayName("A small player stays small, and the body holds still 80 ticks before it rises")
    void theLongerPause() {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final PlayerPosition position = positionWithVelocity(2.0, 1.0);
        final LevelScenePlayer player = playerIn(SHRUNK, runtimeState, position);

        // Execute
        player.dieByTimeUp();
        for (int tick = 0; tick < PLAYER_TIME_UP_DEATH_PAUSE_TICKS - 1; tick++) {
            runtimeState.decrementDeathPause();
        }
        final boolean pausingOnTheLastTick = runtimeState.isDeathPausing();
        runtimeState.decrementDeathPause();

        // Verify
        verify(player, never()).setMode(any());
        assertThat(PLAYER_TIME_UP_DEATH_PAUSE_TICKS).isEqualTo(80);
        assertThat(pausingOnTheLastTick).isTrue();
        assertThat(runtimeState.isDeathPausing()).isFalse();
        assertThat(runtimeState.isDyingByTimeUp()).isTrue();
        assertThat(position.getDX()).isCloseTo(0.0, within(TOLERANCE));
        assertThat(position.getDY()).isCloseTo(PLAYER_DEATH_RISE_Y_VELOCITY, within(TOLERANCE));
    }

    @Test
    @DisplayName("A flashing player is killed too, and the flashing ends")
    void aFlashingPlayerDies() {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setHurtInvincibilityCounter(40);
        final LevelScenePlayer player = playerIn(SHRUNK, runtimeState, positionWithVelocity(0, 0));

        // Execute
        player.dieByTimeUp();

        // Verify
        assertThat(runtimeState.getDeathKind()).isEqualTo(TIME_UP);
        assertThat(runtimeState.getHurtInvincibilityCounter()).isZero();
    }

    @Test
    @DisplayName("A player already dying is left alone")
    void aDyingPlayerIsLeftAlone() {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final LevelScenePlayer player = playerIn(SHRUNK, runtimeState, positionWithVelocity(0, 0));
        player.die();

        // Execute
        player.dieByTimeUp();

        // Verify
        assertThat(runtimeState.getDeathKind()).isEqualTo(THROE);
        verify(player, times(1)).announceDeath(any());
    }

    private LevelScenePlayer playerIn(
        final PlayerMode mode,
        final PlayerRuntimeState runtimeState,
        final PlayerPosition position
    ) {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getMode()).thenReturn(mode);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getPosition()).thenReturn(position);
        doCallRealMethod().when(player).die();
        doCallRealMethod().when(player).dieByTimeUp();
        return player;
    }

    private PlayerPosition positionWithVelocity(
        final double dx,
        final double dy
    ) {
        final PlayerPosition position = new PlayerPosition();
        position.setDX(dx);
        position.setDY(dy);
        return position;
    }
}
