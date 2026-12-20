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
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.LAVA;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.THROE;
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

/** Touching lava kills as the clock running out does: small at once, the longer pause, then the rise and fall. */
class PlayerLavaDeathTest {
    private static final double TOLERANCE = 1e-9;

    @ParameterizedTest
    @EnumSource(value = PlayerMode.class, names = {"NORMAL", "FIRE", "RACCOON", "TANOOKI"})
    @DisplayName("A player of any large suit turns small at once, with no power-down, and dies in the lava")
    void everySuitTurnsSmallAtOnce(final PlayerMode mode) {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final LevelScenePlayer player = playerIn(mode, runtimeState, new PlayerPosition());

        // Execute
        player.dieInLava();

        // Verify
        verify(player).setMode(SHRUNK);
        assertThat(runtimeState.isTransitioning()).as("No power-down transition").isFalse();
        assertThat(runtimeState.getDeathKind()).isEqualTo(LAVA);
        verify(player).announceDeath(LAVA);
    }

    @Test
    @DisplayName("The body holds still 80 ticks before it rises, as in a time-up death")
    void theTimeUpPause() {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final PlayerPosition position = new PlayerPosition();
        position.setDX(2.0);
        final LevelScenePlayer player = playerIn(SHRUNK, runtimeState, position);

        // Execute
        player.dieInLava();
        for (int tick = 0; tick < PLAYER_TIME_UP_DEATH_PAUSE_TICKS - 1; tick++) {
            runtimeState.decrementDeathPause();
        }
        final boolean pausingOnTheLastTick = runtimeState.isDeathPausing();
        runtimeState.decrementDeathPause();

        // Verify
        verify(player, never()).setMode(any());
        assertThat(pausingOnTheLastTick).isTrue();
        assertThat(runtimeState.isDeathPausing()).isFalse();
        assertThat(runtimeState.isDyingByTimeUp()).as("No TIME-UP message follows").isFalse();
        assertThat(position.getDX()).isCloseTo(0.0, within(TOLERANCE));
        assertThat(position.getDY()).isCloseTo(PLAYER_DEATH_RISE_Y_VELOCITY, within(TOLERANCE));
    }

    @Test
    @DisplayName("A flashing or star-invincible player dies in the lava too")
    void invincibilityDoesNotSave() {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setHurtInvincibilityCounter(40);
        runtimeState.startStarInvincibility();
        final LevelScenePlayer player = playerIn(SHRUNK, runtimeState, new PlayerPosition());

        // Execute
        player.dieInLava();

        // Verify
        assertThat(runtimeState.getDeathKind()).isEqualTo(LAVA);
        assertThat(runtimeState.getHurtInvincibilityCounter()).isZero();
    }

    @Test
    @DisplayName("A player already dying is left alone")
    void aDyingPlayerIsLeftAlone() {
        // Prepare
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final LevelScenePlayer player = playerIn(SHRUNK, runtimeState, new PlayerPosition());
        player.die();

        // Execute
        player.dieInLava();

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
        doCallRealMethod().when(player).dieInLava();
        return player;
    }
}
