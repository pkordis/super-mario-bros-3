package house.x1337.app.smb3.game.player.level.death;

import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.event.PlayerDeathFallEndedEvent;
import house.x1337.app.smb3.model.event.PlayerTimerExpiredEvent;
import house.x1337.app.smb3.model.event.TimeUpEndedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The clock running out kills every player by time-up. Once the body has fallen off the level, TIME-UP rises from
 * line 255, 2 px on the first tick and one more on each next, stops at line 85 on the 17th tick, holds for 112 ticks
 * and then ends the death.
 */
class TimeUpTest {
    private final GameEventBus bus = new GameEventBus();
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final LevelScenePlayer player = mock(LevelScenePlayer.class);
    private final List<Player> players = new ArrayList<>(List.of(player));
    private TimeUp timeUp;

    @BeforeEach
    void prepare() {
        when(gameEngine.getGameEventBus()).thenReturn(bus);
        when(gameEngine.getAllPlayers()).thenReturn(players);
        doAnswer(invocation -> {
            bus.publish(invocation.getArgument(0));
            return null;
        }).when(gameEngine).publish(any());
        timeUp = new TimeUp(gameEngine);
        timeUp.subscribe();
    }

    @Test
    @DisplayName("The clock running out kills every player in the level by time-up")
    void theClockKillsThePlayers() {
        // Execute
        bus.publish(new PlayerTimerExpiredEvent());

        // Verify
        verify(player).dieByTimeUp();
        assertThat(timeUp.isUnderway()).isTrue();
        assertThat(timeUp.isShown()).as("Not before the body is gone").isFalse();
    }

    @Test
    @DisplayName("A body falling off after another death shows no message")
    void anotherDeathShowsNothing() {
        // Execute
        bus.publish(new PlayerDeathFallEndedEvent());
        tick(200);

        // Verify
        assertThat(timeUp.isShown()).isFalse();
        verify(gameEngine, never()).publish(isA(TimeUpEndedEvent.class));
    }

    @Test
    @DisplayName("The message rises faster on each tick and stops at line 85 on its 17th")
    void theMessageRises() {
        // Prepare
        bus.publish(new PlayerTimerExpiredEvent());
        bus.publish(new PlayerDeathFallEndedEvent());
        final List<Integer> lines = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 18; tick++) {
            timeUp.tick();
            lines.add(timeUp.getY());
        }

        // Verify
        assertThat(lines).containsExactly(
            253, 250, 246, 241, 235, 228, 220, 211, 201, 190, 178, 165, 151, 136, 120, 103, 85, 85
        );
    }

    @Test
    @DisplayName("Once stopped the message holds for 112 ticks, then the death ends, once")
    void theMessageHoldsThenEndsTheDeath() {
        // Prepare
        final List<TimeUpEndedEvent> ends = new ArrayList<>();
        bus.subscribe(TimeUpEndedEvent.class, ends::add);
        bus.publish(new PlayerTimerExpiredEvent());
        bus.publish(new PlayerDeathFallEndedEvent());

        // Execute
        tick(17 + 111);
        final int endsBeforeTheLastHoldTick = ends.size();
        tick(1);
        tick(50);

        // Verify
        assertThat(endsBeforeTheLastHoldTick).isZero();
        assertThat(ends).hasSize(1);
        assertThat(timeUp.getY()).isEqualTo(85);
    }

    @Test
    @DisplayName("A new run of the level forgets the time-up")
    void theResetForgetsIt() {
        // Prepare
        bus.publish(new PlayerTimerExpiredEvent());
        bus.publish(new PlayerDeathFallEndedEvent());
        tick(5);

        // Execute
        timeUp.reset();

        // Verify
        assertThat(timeUp.isUnderway()).isFalse();
        assertThat(timeUp.isShown()).isFalse();
    }

    private void tick(final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            timeUp.tick();
        }
    }
}
