package house.x1337.app.smb3.game.bonus.spade;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.player.PlayerData;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.SoundEffect.MOVE_CURSOR;
import static house.x1337.app.smb3.enumeration.SoundEffect.WRONG;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.DONE;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.SLOWING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.SPINNING;

/**
 * The spade game's roulette: three bands of the same pictures spinning, the top and bottom one way and the middle one
 * the other. Each press stops the next band, once the one above it is slowing down. When the last band settles, three
 * bands on the same picture win its lives ({@link SpadeGamePrize}); anything else is a miss, and the game ends
 * {@value #AFTER_A_MISS_TICKS} ticks later. See kb/spade-game.md, "The roulette".
 *
 * <p>A stopped band spins on for a random number of ticks before it slows: {@link #STOP_DELAYS} gives each band's
 * shortest wait, {@link #STOP_DELAY_RANGES} how many more it can wait.
 */
@Getter
public final class SpadeGameRoulette {
    static final List<Integer> SPEEDS = List.of(112, -112, 127);
    static final List<Integer> STOP_DELAYS = List.of(32, 32, 64);
    static final List<Integer> STOP_DELAY_RANGES = List.of(16, 32, 64);
    static final int AFTER_A_MISS_TICKS = 80;

    private final List<RouletteBand> bands = SPEEDS.stream().map(RouletteBand::new).toList();
    private final RandomGenerator random;
    private SpadeGamePrize prize;
    private int missCountdown;
    private boolean over;

    public SpadeGameRoulette(final RandomGenerator random) {
        this.random = random;
    }

    /**
     * @param pressed whether a stop key was pressed this tick
     * @return the sounds this tick makes
     */
    public List<SoundEffect> tick(
        final boolean pressed,
        final PlayerData playerData
    ) {
        final List<SoundEffect> sounds = new ArrayList<>();
        if (over) {
            return sounds;
        }
        if (prize != null) {
            prize.tick(playerData).ifPresent(sounds::add);
            over = prize.isOver();
            return sounds;
        }
        if (missCountdown > 0) {
            missCountdown--;
            over = missCountdown == 0;
            return sounds;
        }
        if (pressed && stopTheNextBand()) {
            sounds.add(MOVE_CURSOR);
        }
        // The last band first: its settling decides the game
        for (int index = bands.size() - 1; index >= 0; index--) {
            final RouletteBandTick tick = bands.get(index).tick();
            if (tick == RouletteBandTick.HIT_THE_LOCK) {
                sounds.add(ENEMY_STOMP);
            }
            if (tick == RouletteBandTick.SETTLED && index == bands.size() - 1) {
                final Optional<RoulettePicture> lined = linedUpPicture();
                if (lined.isPresent()) {
                    prize = new SpadeGamePrize(lined.get().getLives());
                    return sounds;
                }
                sounds.add(WRONG);
                missCountdown = AFTER_A_MISS_TICKS;
            }
        }
        return sounds;
    }

    /** @return whether the ringing of the spinning bands is heard: until the last band has settled */
    public boolean isRinging() {
        return prize == null && lastBand().getState() != DONE;
    }

    public Optional<SpadeGamePrize> findPrize() {
        return Optional.ofNullable(prize);
    }

    private boolean stopTheNextBand() {
        for (int index = 0; index < bands.size(); index++) {
            final RouletteBand band = bands.get(index);
            if (band.getState() != SPINNING) {
                continue;
            }
            if (index > 0 && bands.get(index - 1).getState().isAtMost(SLOWING)) {
                return false;
            }
            band.stop(STOP_DELAYS.get(index) + random.nextInt(STOP_DELAY_RANGES.get(index)));
            return true;
        }
        return false;
    }

    private Optional<RoulettePicture> linedUpPicture() {
        final RoulettePicture first = bands.getFirst().getPicture();
        return bands.stream().allMatch(band -> band.getPicture() == first)
            ? Optional.of(first)
            : Optional.empty();
    }

    private RouletteBand lastBand() {
        return bands.getLast();
    }
}
