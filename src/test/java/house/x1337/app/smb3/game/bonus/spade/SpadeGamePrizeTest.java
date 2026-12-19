package house.x1337.app.smb3.game.bonus.spade;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.player.PlayerData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.ONE_UP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** The prize: the "n UP" rising, the lives one 1-up sound apart, and the end after the last one. */
class SpadeGamePrizeTest {
    private final PlayerData playerData = mock(PlayerData.class);

    @Test
    @DisplayName("The n UP rises 4 pixels a tick from 240 and stops once above 96")
    void theRise() {
        // Prepare
        final SpadeGamePrize prize = new SpadeGamePrize(3);

        // Execute
        tick(prize, 1);
        final int afterOneTick = prize.getY();
        tick(prize, 36);

        // Verify
        assertThat(afterOneTick).isEqualTo(236);
        assertThat(prize.getY()).isEqualTo(92);
        assertThat(prize.getLivesLeft()).isEqualTo(3);
        tick(prize, 1);
        assertThat(prize.getY()).as("Risen").isEqualTo(92);
    }

    @Test
    @DisplayName("The lives come one 1-up sound apart, and the game ends 160 ticks after the last one")
    void theLives() {
        // Prepare
        final SpadeGamePrize prize = new SpadeGamePrize(2);
        tick(prize, 37);
        final List<Integer> oneUpTicks = new ArrayList<>();

        // Execute
        int tick = 0;
        while (!prize.isOver() && tick < 1000) {
            tick++;
            final Optional<SoundEffect> sound = prize.tick(playerData);
            if (sound.isPresent()) {
                assertThat(sound.get()).isEqualTo(ONE_UP);
                oneUpTicks.add(tick);
            }
        }

        // Verify
        assertThat(oneUpTicks).containsExactly(1, 1 + SpadeGamePrize.ONE_UP_SOUND_TICKS);
        assertThat(tick).isEqualTo(oneUpTicks.getLast() + SpadeGamePrize.AFTER_THE_LAST_LIFE_TICKS);
        verify(playerData, times(2)).addLives(1);
    }

    private void tick(
        final SpadeGamePrize prize,
        final int ticks
    ) {
        for (int tick = 0; tick < ticks; tick++) {
            prize.tick(playerData);
        }
    }
}
