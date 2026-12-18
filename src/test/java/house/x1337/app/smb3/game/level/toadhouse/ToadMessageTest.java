package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.enumeration.SoundEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.FONT_BEEP;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.BOARD_ROWS;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.COLUMNS;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.FIRST_LETTER_DELAY;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.LETTER_FRAMES;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.PLAYER_HOLD_FRAMES;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.ROWS;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.STANDARD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Toad's message: the board row by row, a pause, then one letter every few frames, a beep on every other letter. */
class ToadMessageTest {
    private final ToadMessage message = new ToadMessage(STANDARD);

    @Test
    @DisplayName("The board appears one row a frame, before any letter")
    void theBoardAppearsRowByRow() {
        // Execute & Verify
        for (int row = 1; row <= BOARD_ROWS; row++) {
            message.tick();
            assertThat(message.getBoardRowsShown()).isEqualTo(row);
            assertThat(message.getLettersShown()).isZero();
        }
    }

    @Test
    @DisplayName("The first letter comes after the pause, then one more every few frames")
    void theLettersFollowAtTheirPace() {
        // Prepare
        tick(BOARD_ROWS + FIRST_LETTER_DELAY - 1);

        // Execute & Verify
        assertThat(message.getLettersShown()).isZero();
        tick(1);
        assertThat(message.getLettersShown()).isEqualTo(1);
        tick(LETTER_FRAMES - 1);
        assertThat(message.getLettersShown()).as("Not yet the second").isEqualTo(1);
        tick(1);
        assertThat(message.getLettersShown()).isEqualTo(2);
    }

    @Test
    @DisplayName("Every cell is written, spaces too, and the message then stays whole")
    void theWholeMessageIsWritten() {
        // Execute
        tick(BOARD_ROWS + FIRST_LETTER_DELAY + ROWS * COLUMNS * LETTER_FRAMES + 100);

        // Verify
        assertThat(message.getLettersShown()).isEqualTo(ROWS * COLUMNS);
        assertThat(message.letterAt(1)).isEqualTo('P');
    }

    @Test
    @DisplayName("A letter beeps in every other column, a space never does")
    void everyOtherLetterBeeps() {
        // Prepare
        tick(BOARD_ROWS + FIRST_LETTER_DELAY - 1);
        final List<Integer> beeps = new ArrayList<>();

        // Execute
        for (int frame = 0; frame < COLUMNS * LETTER_FRAMES; frame++) {
            final int before = message.getLettersShown();
            final Optional<SoundEffect> sound = message.tick();
            if (sound.isPresent()) {
                assertThat(sound).contains(FONT_BEEP);
                assertThat(message.getLettersShown()).isEqualTo(before + 1);
                beeps.add(message.getLettersShown() - 1);
            }
        }

        // Verify - " Pick a box.   ": columns 2 (i), 4 (k), 6 (a), 8 (b), 10 (x); 0 and 12-14 are spaces
        assertThat(beeps).containsExactly(2, 4, 6, 8, 10);
    }

    @Test
    @DisplayName("The player is held for the start of the message only")
    void thePlayerIsHeldForTheStart() {
        // Execute & Verify
        tick(PLAYER_HOLD_FRAMES - 1);
        assertThat(message.isHoldingThePlayer()).isTrue();
        tick(1);
        assertThat(message.isHoldingThePlayer()).isFalse();
    }

    @Test
    @DisplayName("A message of the wrong size is refused")
    void aWrongSizeIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> new ToadMessage(List.of("Too short")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private void tick(final int frames) {
        for (int frame = 0; frame < frames; frame++) {
            message.tick();
        }
    }
}
