package house.x1337.app.smb3.game.bonus.spade;

import house.x1337.app.smb3.enumeration.SoundEffect;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.FONT_BEEP;

/**
 * The room before the spade game: the instruction box opens one row a tick, the instructions are typed into it, and
 * the room ends {@value #WAIT_TICKS} ticks after the last letter, or at once on a press once the typing has begun.
 * See kb/spade-game.md, "The instruction room".
 *
 * <p>The first letter comes on tick {@value #FIRST_LETTER_TICK}, then one every {@value #LETTER_TICKS} ticks, and one
 * step more ends the text. A line break takes no step of its own. Counting the line breaks and the end as places of
 * their own, a step beeps when any place it passes is an odd one.
 */
public final class SpadeGameRoom {
    public static final List<String> TEXT = List.of(
        "Line up the pictures and",
        "get a prize!",
        "You only get one try."
    );
    public static final int BOX_ROWS = 5;
    static final int FIRST_LETTER_TICK = 9;
    static final int LETTER_TICKS = 4;
    static final int WAIT_TICKS = 160;

    private final List<Boolean> beepingSteps = new ArrayList<>();
    private int ticks;
    private int steps;
    @Getter
    private boolean over;

    public SpadeGameRoom() {
        int place = 0;
        boolean breakIsOdd = false;
        for (int line = 0; line < TEXT.size(); line++) {
            for (int letter = 0; letter < TEXT.get(line).length(); letter++) {
                beepingSteps.add(breakIsOdd || place % 2 == 1);
                breakIsOdd = false;
                place++;
            }
            breakIsOdd = line < TEXT.size() - 1 && place % 2 == 1;
            place++;
        }
        // The end takes the place after the last letter
        beepingSteps.add((place - 1) % 2 == 1);
    }

    /**
     * @param pressed whether a skip key was pressed this tick
     * @return the beep of a typed letter, if any
     */
    public Optional<SoundEffect> tick(final boolean pressed) {
        if (over) {
            return Optional.empty();
        }
        ticks++;
        if (pressed && ticks > BOX_ROWS) {
            over = true;
            return Optional.empty();
        }
        final int lastStepTick = FIRST_LETTER_TICK + (beepingSteps.size() - 1) * LETTER_TICKS;
        if (ticks >= lastStepTick + WAIT_TICKS) {
            over = true;
            return Optional.empty();
        }
        if (ticks < FIRST_LETTER_TICK || ticks > lastStepTick || (ticks - FIRST_LETTER_TICK) % LETTER_TICKS != 0) {
            return Optional.empty();
        }
        final boolean beeps = beepingSteps.get(steps);
        steps++;
        return beeps ? Optional.of(FONT_BEEP) : Optional.empty();
    }

    public int getBoxRowsShown() {
        return Math.clamp(ticks, 0, BOX_ROWS);
    }

    /** @return how many letters are typed, across the lines in reading order */
    public int getLettersShown() {
        return Math.clamp(steps, 0, beepingSteps.size() - 1);
    }
}
