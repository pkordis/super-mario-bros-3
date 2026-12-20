package house.x1337.app.smb3.game.object.level.enemy.rotodisc;

import house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection;
import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.COUNTER_CLOCK_WISE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** The disc's top-left relative to the pivot tile's top-left, tick by tick. */
class RotoDiscOrbitTest {
    private static final int TURN_TICKS = 160;

    @Test
    @DisplayName("It starts due west of the pivot, a little lower going clockwise than counter-clockwise")
    void itStartsInTheWest() {
        // Execute
        final RotoDiscOrbit clockWise = new RotoDiscOrbit(CLOCK_WISE);
        final RotoDiscOrbit counterClockWise = new RotoDiscOrbit(COUNTER_CLOCK_WISE);

        // Verify
        assertThat(of(clockWise.offsetX(), clockWise.offsetY())).isEqualTo(of(-48, 3));
        assertThat(of(counterClockWise.offsetX(), counterClockWise.offsetY())).isEqualTo(of(-48, -2));
    }

    @ParameterizedTest
    @CsvSource({
        "CLOCK_WISE, 1, -48, 0",
        "CLOCK_WISE, 10, -46, -20",
        "CLOCK_WISE, 40, -1, -50",
        "CLOCK_WISE, 80, 52, -2",
        "CLOCK_WISE, 120, 4, 50",
        "CLOCK_WISE, 159, -48, 5",
        "COUNTER_CLOCK_WISE, 1, -48, 0",
        "COUNTER_CLOCK_WISE, 40, -1, 50",
        "COUNTER_CLOCK_WISE, 80, 52, 3",
        "COUNTER_CLOCK_WISE, 120, 4, -50"
    })
    @DisplayName("It goes north first clockwise and south first counter-clockwise, on a circle of about 50 px")
    void itGoesRound(final RotoDiscDirection direction, final int ticks, final int x, final int y) {
        // Prepare
        final RotoDiscOrbit orbit = new RotoDiscOrbit(direction);

        // Execute
        advance(orbit, ticks);

        // Verify
        assertThat(of(orbit.offsetX(), orbit.offsetY())).isEqualTo(of(x, y));
    }

    @ParameterizedTest
    @EnumSource(RotoDiscDirection.class)
    @DisplayName("A turn takes 160 ticks, and every turn follows the same path")
    void aTurnTakes160Ticks(final RotoDiscDirection direction) {
        // Prepare
        final RotoDiscOrbit orbit = new RotoDiscOrbit(direction);

        // Execute
        final List<Coordinates> firstTurn = turn(orbit);
        final List<Coordinates> secondTurn = turn(orbit);

        // Verify
        assertThat(secondTurn).isEqualTo(firstTurn);
        final RotoDiscOrbit start = new RotoDiscOrbit(direction);
        assertThat(firstTurn.getFirst()).isEqualTo(of(start.offsetX(), start.offsetY()));
        assertThat(firstTurn)
            .extracting(Coordinates::x)
            .allSatisfy(x -> assertThat(x).isBetween(-48, 52))
            .contains(-48, 52);
        assertThat(firstTurn)
            .extracting(Coordinates::y)
            .allSatisfy(y -> assertThat(y).isBetween(-50, 50))
            .contains(-50, 50);
    }

    private List<Coordinates> turn(final RotoDiscOrbit orbit) {
        final List<Coordinates> path = new ArrayList<>();
        for (int tick = 0; tick < TURN_TICKS; tick++) {
            path.add(of(orbit.offsetX(), orbit.offsetY()));
            orbit.advance();
        }
        return path;
    }

    private void advance(final RotoDiscOrbit orbit, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            orbit.advance();
        }
    }

}
