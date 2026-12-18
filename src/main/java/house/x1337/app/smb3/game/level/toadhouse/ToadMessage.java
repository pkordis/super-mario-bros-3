package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.enumeration.SoundEffect;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.FONT_BEEP;
import static java.lang.Math.clamp;

/**
 * Toad's message as it is written, one frame at a time: the board appears row by row, then the letters follow one by
 * one, a beep on every other letter, while the player waits for the start of it. See kb/toad-house.md, "Toad's
 * message".
 */
public final class ToadMessage {
    public static final int COLUMNS = 15;
    public static final int ROWS = 6;
    public static final int BOARD_ROWS = 8;
    public static final List<String> STANDARD = List.of(
        " Pick a box.   ",
        " Its contents  ",
        " will help you ",
        " on your way.  ",
        "               ",
        "               "
    );
    static final int FIRST_LETTER_DELAY = 16;
    static final int LETTER_FRAMES = 4;
    static final int PLAYER_HOLD_FRAMES = 255;

    private final String text;
    private int frames;

    /** @param rows {@value #ROWS} rows of {@value #COLUMNS} characters each, spaces included */
    public ToadMessage(final List<String> rows) {
        if (rows.size() != ROWS || rows.stream().anyMatch(row -> row.length() != COLUMNS)) {
            throw new IllegalArgumentException("A message is " + ROWS + " rows of " + COLUMNS + " characters");
        }
        this.text = String.join("", rows);
    }

    /** @return the beep of a letter written on this frame */
    public Optional<SoundEffect> tick() {
        final int before = getLettersShown();
        frames++;
        final int shown = getLettersShown();
        if (shown == before) {
            return Optional.empty();
        }
        final int index = shown - 1;
        return text.charAt(index) != ' ' && index % COLUMNS % 2 == 0 ? Optional.of(FONT_BEEP) : Optional.empty();
    }

    public int getBoardRowsShown() {
        return clamp(frames, 0, BOARD_ROWS);
    }

    public int getLettersShown() {
        final int sinceFirstLetter = frames - BOARD_ROWS - FIRST_LETTER_DELAY;
        return sinceFirstLetter < 0 ? 0 : clamp(sinceFirstLetter / LETTER_FRAMES + 1, 0, text.length());
    }

    public char letterAt(final int index) {
        return text.charAt(index);
    }

    public boolean isHoldingThePlayer() {
        return frames < PLAYER_HOLD_FRAMES;
    }
}
