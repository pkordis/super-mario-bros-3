package house.x1337.app.smb3.game.engine.fade;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The closing border paints one band of 8 pixels a tick, top, bottom, right and left in turn, 49 bands in all.
 */
class ClosingBorderTest {
    @Test
    @DisplayName("Nothing is painted before the first tick")
    void nothingBeforeTheFirstTick() {
        // Prepare
        final ClosingBorder border = new ClosingBorder();

        // Execute & Verify
        assertThat(sides(border)).containsExactly(0, 0, 0, 0);
        assertThat(border.isClosed()).isFalse();
    }

    @Test
    @DisplayName("The sides close in turn: top, bottom, right, left, a band each")
    void theSidesCloseInTurn() {
        // Prepare
        final ClosingBorder border = new ClosingBorder();
        final List<List<Integer>> bySide = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 5; tick++) {
            border.advance();
            bySide.add(sides(border));
        }

        // Verify
        assertThat(bySide).containsExactly(
            List.of(8, 0, 0, 0),
            List.of(8, 8, 0, 0),
            List.of(8, 8, 8, 0),
            List.of(8, 8, 8, 8),
            List.of(16, 8, 8, 8)
        );
    }

    @Test
    @DisplayName("After 49 bands the top has 13, the others 12, and further ticks paint nothing more")
    void closedAfterFortyNineBands() {
        // Prepare
        final ClosingBorder border = new ClosingBorder();

        // Execute
        for (int tick = 0; tick < 48; tick++) {
            border.advance();
        }
        final boolean closedEarly = border.isClosed();
        border.advance();
        border.advance();

        // Verify
        assertThat(closedEarly).as("Closed after 48 bands").isFalse();
        assertThat(border.isClosed()).isTrue();
        assertThat(sides(border)).containsExactly(104, 96, 96, 96);
    }

    @Test
    @DisplayName("The HUD's six rows turn black one a tick from the top, on ticks 44 to 49")
    void blackensTheHudFromTheTop() {
        // Prepare
        final ClosingBorder border = new ClosingBorder();
        final List<Integer> firstBlackTick = new ArrayList<>(List.of(0, 0, 0, 0, 0, 0));

        // Execute
        for (int tick = 1; tick <= 49; tick++) {
            border.advance();
            for (int row = 0; row < 6; row++) {
                if (firstBlackTick.get(row) == 0 && border.isHudRowBlack(row)) {
                    firstBlackTick.set(row, tick);
                }
            }
        }

        // Verify
        assertThat(firstBlackTick).as("First tick each row is black").containsExactly(44, 45, 46, 47, 48, 49);
    }

    private List<Integer> sides(final ClosingBorder border) {
        return List.of(border.getTopPixels(), border.getBottomPixels(), border.getRightPixels(),
            border.getLeftPixels());
    }
}
