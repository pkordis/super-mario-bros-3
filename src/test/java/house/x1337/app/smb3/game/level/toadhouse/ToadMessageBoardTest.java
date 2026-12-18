package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.game.text.DialogFont;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.BOARD_ROWS;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.FIRST_LETTER_DELAY;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.LETTER_FRAMES;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.STANDARD;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessageBoard.ROW_HEIGHT;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessageBoard.TEXT_LEFT;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessageBoard.TEXT_TOP;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessageBoard.WIDTH;
import static house.x1337.app.smb3.game.text.DialogFont.BLACK;
import static house.x1337.app.smb3.game.text.DialogFont.GLYPH_SIZE;
import static org.assertj.core.api.Assertions.assertThat;

/** The board shows the rows and the letters the message has reached, the letters in black over its green. */
class ToadMessageBoardTest {
    private static final int GREEN = 0xFFB3F3CC;

    private final ToadMessage message = new ToadMessage(STANDARD);
    private final ToadMessageBoard board = new ToadMessageBoard(message, new DialogFont());

    @Test
    @DisplayName("Only the rows shown so far are drawn")
    void onlyTheRowsShownAreDrawn() {
        // Prepare
        tick(3);

        // Execute
        final int[] pixels = board.paint();

        // Verify - the middle of the board's third and fourth rows
        assertThat(pixels[(3 * ROW_HEIGHT - 4) * WIDTH + WIDTH / 2]).as("The third row").isEqualTo(GREEN);
        assertThat(pixels[(3 * ROW_HEIGHT + 4) * WIDTH + WIDTH / 2]).as("The fourth row is not there yet").isZero();
    }

    @Test
    @DisplayName("A letter is written in black over the green of its cell once its turn comes, and not before")
    void aLetterIsWrittenOverItsCell() {
        // Prepare - " P": the space, then the P
        tick(BOARD_ROWS + FIRST_LETTER_DELAY);
        final int left = TEXT_LEFT + GLYPH_SIZE;

        // Execute
        final int[] before = board.paint();
        tick(LETTER_FRAMES);
        final int[] after = board.paint();

        // Verify
        assertThat(cell(before, left)).as("Green only before").containsOnly(GREEN);
        assertThat(cell(after, left)).as("Black ink on green after").contains(BLACK, GREEN).containsOnly(BLACK, GREEN);
    }

    private int[] cell(
        final int[] pixels,
        final int left
    ) {
        return IntStream.range(0, GLYPH_SIZE * GLYPH_SIZE)
            .map(index -> pixels[(TEXT_TOP + index / GLYPH_SIZE) * WIDTH + left + index % GLYPH_SIZE])
            .toArray();
    }

    private void tick(final int frames) {
        for (int frame = 0; frame < frames; frame++) {
            message.tick();
        }
    }
}
