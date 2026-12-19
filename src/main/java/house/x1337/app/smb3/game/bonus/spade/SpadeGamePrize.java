package house.x1337.app.smb3.game.bonus.spade;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.player.PlayerData;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.ONE_UP;

/**
 * The lives a lined-up picture pays: its "n UP" rises from below the screen, then the lives are given one 1-up sound
 * apart, and the game ends {@value #AFTER_THE_LAST_LIFE_TICKS} ticks after the last one. See kb/spade-game.md,
 * "The prize".
 */
@Getter
public final class SpadeGamePrize {
    static final int START_Y = 240;
    static final int RISE_PER_TICK = 4;
    static final int RISEN_Y = 96;
    static final int BEFORE_THE_FIRST_LIFE_TICKS = 80;
    static final int AFTER_THE_LAST_LIFE_TICKS = 160;
    static final int ONE_UP_SOUND_TICKS = 48;

    private final int lives;
    private int y = START_Y;
    private int livesLeft;
    private int countdown;
    private int oneUpSoundTicks;
    private boolean over;

    public SpadeGamePrize(final int lives) {
        this.lives = lives;
    }

    Optional<SoundEffect> tick(final PlayerData playerData) {
        if (over) {
            return Optional.empty();
        }
        if (oneUpSoundTicks > 0) {
            oneUpSoundTicks--;
        }
        if (countdown == 0) {
            y -= RISE_PER_TICK;
            if (y < RISEN_Y) {
                livesLeft = lives;
                countdown = BEFORE_THE_FIRST_LIFE_TICKS;
            }
            return Optional.empty();
        }
        countdown--;
        if (countdown == 0) {
            over = true;
            return Optional.empty();
        }
        if (oneUpSoundTicks > 0 || livesLeft == 0) {
            return Optional.empty();
        }
        countdown = AFTER_THE_LAST_LIFE_TICKS;
        livesLeft--;
        oneUpSoundTicks = ONE_UP_SOUND_TICKS;
        playerData.addLives(1);
        return Optional.of(ONE_UP);
    }
}
