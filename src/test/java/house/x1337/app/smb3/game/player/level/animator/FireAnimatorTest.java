package house.x1337.app.smb3.game.player.level.animator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.model.game.player.PlayerRuntimeState.FIREBALL_THROW_POSE_TICKS;
import static org.assertj.core.api.Assertions.assertThat;

/** Which throw frame Fire Mario shows as the throw countdown runs down. */
class FireAnimatorTest {
    private final FireAnimator animator = new FireAnimator(null, null);

    @Test
    @DisplayName("Counts 11 to 8 show the first frame, 7 to 4 the second and 3 to 1 the last")
    void theThrowFrames() {
        // Prepare
        final int[] expected = {2, 2, 2, 1, 1, 1, 1, 0, 0, 0, 0};

        // Execute & Verify
        for (int countdown = 1; countdown <= FIREBALL_THROW_POSE_TICKS; countdown++) {
            assertThat(animator.throwFrame(countdown, 3))
                .as("Countdown %d", countdown)
                .isEqualTo(expected[countdown - 1]);
        }
    }

    @Test
    @DisplayName("It draws the fire suit, from its own folder")
    void itIsTheFireSuit() {
        // Execute & Verify
        assertThat(animator.getMode()).isEqualTo(FIRE);
    }
}
