package house.x1337.app.smb3.game.player;

import house.x1337.app.smb3.model.event.PlayerTimerExpiredEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.GameConstants.SIMULATION_FPS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** A level with no time: the timer shows 000 and never runs, so time never runs out. */
class PlayerTimerUnlimitedTest {
    @Test
    @DisplayName("With no initial time the timer shows 0 and never counts or expires")
    void noInitialTimeMeansNoLimit() {
        // Prepare
        final PlayerTimer timer = spy(new PlayerTimer());
        timer.setInitialTime(0);

        // Execute
        timer.start();
        boolean stepped = false;
        for (int tick = 0; tick < 5 * SIMULATION_FPS; tick++) {
            stepped |= timer.tick();
        }

        // Verify
        assertThat(stepped).isFalse();
        assertThat(timer.getTime()).isZero();
        assertThat(timer.isShown()).as("The status bar shows 000").isTrue();
        assertThat(timer.isActive()).isFalse();
        verify(timer, never()).publish(any(PlayerTimerExpiredEvent.class));
    }

    @Test
    @DisplayName("Clearing the timer forgets that the last level had no limit")
    void clearingEndsTheUnlimitedTime() {
        // Prepare
        final PlayerTimer timer = spy(new PlayerTimer());
        doNothing().when(timer).publish(any());
        timer.setInitialTime(0);
        timer.start();

        // Execute
        timer.clear();

        // Verify
        assertThat(timer.isShown()).isFalse();
        assertThat(timer.isUnlimited()).isFalse();
    }
}
