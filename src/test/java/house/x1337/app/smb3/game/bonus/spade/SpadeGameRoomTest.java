package house.x1337.app.smb3.game.bonus.spade;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The instruction room: the box, the typing and its beeps, the wait and the skip. */
class SpadeGameRoomTest {

    @Test
    @DisplayName("The box opens a row a tick, the first letter comes on tick 9 and the next one 4 ticks later")
    void theBoxAndTheFirstLetters() {
        // Prepare
        final SpadeGameRoom room = new SpadeGameRoom();

        // Execute
        tick(room, 3);
        final int rowsAfterThree = room.getBoxRowsShown();
        tick(room, 5);
        final int lettersAfterEight = room.getLettersShown();
        tick(room, 1);
        final int lettersAfterNine = room.getLettersShown();
        tick(room, 4);

        // Verify
        assertThat(rowsAfterThree).isEqualTo(3);
        assertThat(room.getBoxRowsShown()).isEqualTo(SpadeGameRoom.BOX_ROWS);
        assertThat(lettersAfterEight).isZero();
        assertThat(lettersAfterNine).isEqualTo(1);
        assertThat(room.getLettersShown()).isEqualTo(2);
    }

    @Test
    @DisplayName("Every other place beeps, the line breaks and the end counted as places")
    void theBeeps() {
        // Prepare
        final SpadeGameRoom room = new SpadeGameRoom();
        final List<Integer> beepingLetters = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 300; tick++) {
            final int before = room.getLettersShown();
            final boolean beeped = room.tick(false).isPresent();
            if (beeped) {
                beepingLetters.add(before);
            }
        }

        // Verify
        final int firstLine = SpadeGameRoom.TEXT.getFirst().length();
        final int secondLine = SpadeGameRoom.TEXT.get(1).length();
        final int letters = SpadeGameRoom.TEXT.stream().mapToInt(String::length).sum();
        assertThat(beepingLetters).as("The first line's odd columns").startsWith(1, 3, 5);
        assertThat(beepingLetters).as("The second line starts after an even break, on an odd place")
            .contains(firstLine, firstLine + 2);
        assertThat(beepingLetters).as("The third line starts after an odd break")
            .contains(firstLine + secondLine);
        assertThat(beepingLetters).as("The end is on an odd place").endsWith(letters);
    }

    @Test
    @DisplayName("Left alone, the room ends 160 ticks after the text")
    void theWait() {
        // Prepare
        final SpadeGameRoom room = new SpadeGameRoom();
        final int letters = SpadeGameRoom.TEXT.stream().mapToInt(String::length).sum();
        final int lastStep = SpadeGameRoom.FIRST_LETTER_TICK + letters * SpadeGameRoom.LETTER_TICKS;

        // Execute
        tick(room, lastStep + SpadeGameRoom.WAIT_TICKS - 1);
        final boolean overOneTickEarly = room.isOver();
        tick(room, 1);

        // Verify
        assertThat(room.getLettersShown()).isEqualTo(letters);
        assertThat(overOneTickEarly).isFalse();
        assertThat(room.isOver()).isTrue();
    }

    @Test
    @DisplayName("A press ends the room once the box is open, and not before")
    void theSkip() {
        // Prepare
        final SpadeGameRoom room = new SpadeGameRoom();

        // Execute
        for (int tick = 0; tick < SpadeGameRoom.BOX_ROWS; tick++) {
            room.tick(true);
        }
        final boolean overWhileTheBoxOpens = room.isOver();
        room.tick(true);

        // Verify
        assertThat(overWhileTheBoxOpens).isFalse();
        assertThat(room.isOver()).isTrue();
    }

    private void tick(
        final SpadeGameRoom room,
        final int ticks
    ) {
        for (int tick = 0; tick < ticks; tick++) {
            room.tick(false);
        }
    }
}
