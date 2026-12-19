package house.x1337.app.smb3.game.bonus.spade;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.player.PlayerData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.SoundEffect.MOVE_CURSOR;
import static house.x1337.app.smb3.enumeration.SoundEffect.WRONG;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.SPINNING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.WAITING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** The roulette: the bands' speeds, the stops in order, the stop delays, the ringing, the miss and the win. */
class SpadeGameRouletteTest {
    private final RandomGenerator lowest = () -> 0L;
    private final PlayerData playerData = mock(PlayerData.class);

    @Test
    @DisplayName("The top and bottom bands spin one way and the middle one the other")
    void theSpeeds() {
        // Prepare
        final SpadeGameRoulette roulette = new SpadeGameRoulette(lowest);

        // Execute
        roulette.tick(false, playerData);

        // Verify
        assertThat(roulette.getBands()).extracting(RouletteBand::getPixel).containsExactly(7, 505, 7);
        assertThat(roulette.isRinging()).isTrue();
    }

    @Test
    @DisplayName("A press stops the next band only once the band above it is slowing down")
    void theStopsInOrder() {
        // Prepare
        final SpadeGameRoulette roulette = new SpadeGameRoulette(lowest);

        // Execute
        final List<SoundEffect> first = roulette.tick(true, playerData);
        final List<SoundEffect> tooSoon = roulette.tick(true, playerData);
        final RouletteBandState middleAfterTheEarlyPress = roulette.getBands().get(1).getState();
        tickUntilTheFirstBandSlows(roulette);
        final List<SoundEffect> second = roulette.tick(true, playerData);

        // Verify
        assertThat(first).containsExactly(MOVE_CURSOR);
        assertThat(tooSoon).isEmpty();
        assertThat(middleAfterTheEarlyPress).isEqualTo(SPINNING);
        assertThat(second).containsExactly(MOVE_CURSOR);
        assertThat(roulette.getBands().get(1).getState()).isEqualTo(WAITING);
    }

    @Test
    @DisplayName("Each band waits its own random delay before it slows")
    void theStopDelays() {
        // Prepare
        final List<Integer> bounds = new ArrayList<>();
        final RandomGenerator recording = new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(final int bound) {
                bounds.add(bound);
                return bound - 1;
            }
        };
        final SpadeGameRoulette roulette = new SpadeGameRoulette(recording);

        // Execute
        roulette.tick(true, playerData);
        final int firstDelay = roulette.getBands().getFirst().getStopCount();

        // Verify
        assertThat(bounds).containsExactly(16);
        assertThat(firstDelay).as("32 + 15, less the tick it was pressed on").isEqualTo(46);
    }

    @Test
    @DisplayName("Three bands on different pictures are a miss: the deny sound, and the end 80 ticks later")
    void aMiss() {
        // Prepare
        SpadeGameRoulette missing = null;
        List<SoundEffect> sounds = List.of();
        for (int press = 0; press < 60 && missing == null; press++) {
            final SpadeGameRoulette roulette = new SpadeGameRoulette(lowest);
            final List<SoundEffect> heard = playUntilTheLastBandSettles(roulette, press, 0);
            if (roulette.findPrize().isEmpty()) {
                missing = roulette;
                sounds = heard;
            }
        }
        assertThat(missing).as("Some timing of the presses misses").isNotNull();

        // Execute
        int ticks = 0;
        while (!missing.isOver() && ticks < 1000) {
            ticks++;
            missing.tick(true, playerData);
        }

        // Verify
        assertThat(sounds).contains(WRONG);
        assertThat(sounds.stream().filter(ENEMY_STOMP::equals).count()).isEqualTo(3);
        assertThat(ticks).isEqualTo(SpadeGameRoulette.AFTER_A_MISS_TICKS);
        assertThat(missing.isRinging()).isFalse();
    }

    @Test
    @DisplayName("Three bands on the same picture win its lives")
    void aWin() {
        // Prepare
        SpadeGameRoulette winning = null;
        for (int press = 0; press < 60 && winning == null; press++) {
            for (int pressTwo = press; pressTwo < press + 60 && winning == null; pressTwo++) {
                final SpadeGameRoulette roulette = new SpadeGameRoulette(lowest);
                playUntilTheLastBandSettles(roulette, press, pressTwo);
                if (roulette.findPrize().isPresent()) {
                    winning = roulette;
                }
            }
        }

        // Execute
        assertThat(winning).as("Some timing of the presses lines the pictures up").isNotNull();
        final RoulettePicture picture = winning.getBands().getFirst().getPicture();

        // Verify
        assertThat(winning.getBands()).extracting(RouletteBand::getPicture).containsOnly(picture);
        assertThat(winning.findPrize().orElseThrow().getLives()).isEqualTo(picture.getLives());
        assertThat(winning.isRinging()).isFalse();
    }

    @Test
    @DisplayName("Mushroom, flower and star pay 2, 3 and 5 lives")
    void thePrizes() {
        // Execute & Verify
        assertThat(RoulettePicture.MUSHROOM.getLives()).isEqualTo(2);
        assertThat(RoulettePicture.FLOWER.getLives()).isEqualTo(3);
        assertThat(RoulettePicture.STAR.getLives()).isEqualTo(5);
    }

    private void tickUntilTheFirstBandSlows(final SpadeGameRoulette roulette) {
        while (roulette.getBands().getFirst().getState().isAtMost(RouletteBandState.SLOWING)) {
            roulette.tick(false, playerData);
        }
    }

    private List<SoundEffect> playUntilTheLastBandSettles(
        final SpadeGameRoulette roulette,
        final int secondPressTick,
        final int thirdPressTick
    ) {
        final List<SoundEffect> sounds = new ArrayList<>(roulette.tick(true, playerData));
        for (int tick = 1; tick < 2000 && roulette.isRinging(); tick++) {
            final boolean press = tick == 40 + secondPressTick || tick == 120 + thirdPressTick;
            sounds.addAll(roulette.tick(press, playerData));
        }
        return sounds;
    }
}
