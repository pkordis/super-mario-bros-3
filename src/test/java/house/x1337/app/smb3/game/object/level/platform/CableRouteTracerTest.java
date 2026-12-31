package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** Following a cable from a platform's center, pixel by pixel, to its ends or around it. */
class CableRouteTracerTest {
    private final CableRouteTracer tracer = new CableRouteTracer();

    @Test
    @DisplayName("A straight cable is followed end to end, from left to right, starting on the pixel nearest the center")
    void aStraightCableIsFollowedEndToEnd() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(40, 100, 48);

        // Execute
        final CableRoute route = tracer.trace(network, of(64, 50)).orElseThrow();

        // Verify
        assertThat(route.size()).isEqualTo(61);
        assertThat(route.pointAt(0)).isEqualTo(of(40, 48));
        assertThat(route.pointAt(60)).isEqualTo(of(100, 48));
        assertThat(route.pointAt(route.startIndex())).isEqualTo(of(64, 48));
        assertThat(route.loop()).isFalse();
        assertThat(route.cogAtStart()).isFalse();
        assertThat(route.cogAtEnd()).isFalse();
        assertThat(route.firstDirection()).as("A straight cable goes right").isEqualTo(1);
    }

    @Test
    @DisplayName("An end has a cog when a cog's cell is within three pixels of its last pixel")
    void aCogIsFoundNextToAnEnd() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(48, 100, 48).cog(2, 3);

        // Execute
        final CableRoute route = tracer.trace(network, of(64, 48)).orElseThrow();

        // Verify
        assertThat(route.cogAtStart()).as("Cell (2, 3) ends one pixel left of x 48").isTrue();
        assertThat(route.cogAtEnd()).isFalse();
        assertThat(route.startsAtOnce()).as("One cog waits for a player").isFalse();
    }

    @Test
    @DisplayName("A cable with a cog at each end waits for a player when neither cog is set to start it")
    void twoPlainCogsWait() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(48, 95, 48).cog(2, 3).cog(6, 3);

        // Execute
        final CableRoute route = tracer.trace(network, of(64, 48)).orElseThrow();

        // Verify
        assertThat(route.cogAtStart()).isTrue();
        assertThat(route.cogAtEnd()).isTrue();
        assertThat(route.startsAtOnce()).isFalse();
    }

    @Test
    @DisplayName("A cable with a cog at each end starts at once when either cog is set to start it")
    void eitherAutoStartCogStartsAtOnce() {
        // Prepare
        final FakeCableNetwork leftSet = new FakeCableNetwork().horizontal(48, 95, 48).autoStartCog(2, 3).cog(6, 3);
        final FakeCableNetwork rightSet = new FakeCableNetwork().horizontal(48, 95, 48).cog(2, 3).autoStartCog(6, 3);

        // Execute
        final CableRoute fromLeft = tracer.trace(leftSet, of(64, 48)).orElseThrow();
        final CableRoute fromRight = tracer.trace(rightSet, of(64, 48)).orElseThrow();

        // Verify
        assertThat(fromLeft.startsAtOnce()).as("Left cog set").isTrue();
        assertThat(fromRight.startsAtOnce()).as("Right cog set").isTrue();
    }

    @Test
    @DisplayName("A cable with one cog, set to start it, and a free end starts at once")
    void oneAutoStartCogStartsAtOnce() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(48, 100, 48).autoStartCog(2, 3);

        // Execute
        final CableRoute route = tracer.trace(network, of(64, 48)).orElseThrow();

        // Verify
        assertThat(route.cogAtEnd()).isFalse();
        assertThat(route.startsAtOnce()).isTrue();
    }

    @Test
    @DisplayName("A cog set to start a platform that is not at an end of the cable does not start it")
    void anAutoStartCogAwayFromTheEndsDoesNotStartIt() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(48, 100, 48).autoStartCog(4, 1);

        // Execute
        final CableRoute route = tracer.trace(network, of(64, 48)).orElseThrow();

        // Verify
        assertThat(route.startsAtOnce()).isFalse();
    }

    @Test
    @DisplayName("A closed cable is a loop, goes once around, has no ends and starts at once")
    void aClosedCableIsALoop() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().rectangle(40, 30, 90, 60);

        // Execute
        final CableRoute route = tracer.trace(network, of(64, 30)).orElseThrow();

        // Verify
        assertThat(route.loop()).isTrue();
        assertThat(route.size()).as("The outline's pixels, each once, the corners cut").isEqualTo(2 * 50 + 2 * 30 - 4);
        assertThat(route.startsAtOnce()).isTrue();
        assertThat(route.cogAtStart()).isFalse();
        assertThat(route.cogAtEnd()).isFalse();
    }

    @Test
    @DisplayName("On the top side of a loop the platform first goes right")
    void onTheTopOfALoopTheFirstWayIsRight() {
        // Prepare
        final CableRoute route = tracer.trace(new FakeCableNetwork().rectangle(40, 30, 90, 60), of(64, 30))
            .orElseThrow();

        // Execute
        final Coordinates next = firstStep(route);

        // Verify
        assertThat(next).isEqualTo(of(65, 30));
    }

    @Test
    @DisplayName("On the bottom side of a loop the platform first goes right too")
    void onTheBottomOfALoopTheFirstWayIsRight() {
        // Prepare
        final CableRoute route = tracer.trace(new FakeCableNetwork().rectangle(40, 30, 90, 60), of(64, 60))
            .orElseThrow();

        // Execute
        final Coordinates next = firstStep(route);

        // Verify
        assertThat(next).isEqualTo(of(65, 60));
    }

    @Test
    @DisplayName("On a hook-shaped cable the platform first goes right, even where that is against the hook's turn")
    void onAHookTheFirstWayIsRight() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork()
            .horizontal(40, 90, 30)
            .vertical(90, 30, 60)
            .horizontal(60, 90, 60);
        final CableRoute route = tracer.trace(network, of(75, 60)).orElseThrow();

        // Execute
        final Coordinates next = firstStep(route);

        // Verify
        assertThat(next).isEqualTo(of(76, 60));
    }

    @Test
    @DisplayName("On a vertical cable the platform first goes down")
    void onAVerticalCableTheFirstWayIsDown() {
        // Prepare
        final CableRoute route = tracer.trace(new FakeCableNetwork().vertical(64, 20, 90), of(64, 48))
            .orElseThrow();

        // Execute
        final Coordinates next = firstStep(route);

        // Verify
        assertThat(next).isEqualTo(of(64, 49));
    }

    @Test
    @DisplayName("At an end of a cable the platform goes the only way there is, even left")
    void atAnEndTheFirstWayIsTheOnlyOne() {
        // Prepare
        final CableRoute route = tracer.trace(new FakeCableNetwork().horizontal(20, 64, 48), of(70, 48))
            .orElseThrow();

        // Execute
        final Coordinates next = firstStep(route);

        // Verify
        assertThat(route.pointAt(route.startIndex())).isEqualTo(of(64, 48));
        assertThat(next).isEqualTo(of(63, 48));
    }
    @Test
    @DisplayName("A staircase cable is crossed diagonally, one pixel on each axis a step")
    void aStaircaseIsCrossedDiagonally() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork();
        for (int step = 0; step < 10; step++) {
            network.pixel(40 + step, 40 + step).pixel(41 + step, 40 + step);
        }

        // Execute
        final CableRoute route = tracer.trace(network, of(44, 44)).orElseThrow();

        // Verify
        for (int index = 1; index < route.size(); index++) {
            final Coordinates from = route.pointAt(index - 1);
            final Coordinates to = route.pointAt(index);
            assertThat(Math.max(Math.abs(to.x() - from.x()), Math.abs(to.y() - from.y())))
                .as("Each step is to a neighboring pixel")
                .isEqualTo(1);
        }
        assertThat(route.size()).as("Ten diagonal steps and the last sideways one").isEqualTo(11);
    }

    @Test
    @DisplayName("A diagonal cable is followed through its diagonal neighbors")
    void aDiagonalCableIsFollowed() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork();
        for (int step = 0; step <= 32; step++) {
            network.pixel(32 + step, 16 + step);
        }

        // Execute
        final CableRoute route = tracer.trace(network, of(48, 32)).orElseThrow();

        // Verify
        assertThat(route.size()).isEqualTo(33);
        assertThat(route.pointAt(route.startIndex())).isEqualTo(of(48, 32));
    }

    @Test
    @DisplayName("No cable within reach of the center gives no route")
    void noCableNearTheCenterGivesNoRoute() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(0, 100, 90);

        // Execute
        final Optional<CableRoute> route = tracer.trace(network, of(64, 48));

        // Verify
        assertThat(route).isEmpty();
    }

    @Test
    @DisplayName("Steep cable tiles meeting at a peak, two pixels thick there, join and lead on to the cog")
    void steepTilesJoinAtAPeak() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork()
            .horizontal(0, 15, 47)
            .tile(1, 2, steepRisingBottom())
            .tile(1, 1, steepRisingTop())
            .tile(2, 1, steepFallingTop())
            .tile(2, 2, steepFallingBottom())
            .horizontal(48, 63, 47)
            .cog(4, 2)
            .cog(-1, 2);

        // Execute
        final CableRoute route = tracer.trace(network, of(8, 47)).orElseThrow();

        // Verify
        assertThat(route.loop()).isFalse();
        assertThat(route.pointAt(0)).isEqualTo(of(0, 47));
        assertThat(route.pointAt(route.size() - 1)).as("The peak is crossed").isEqualTo(of(63, 47));
        assertThat(route.cogAtStart()).isTrue();
        assertThat(route.cogAtEnd()).isTrue();
        assertThatEachStepIsToANeighbor(route);
    }

    @Test
    @DisplayName("Cable tiles whose lines stop short of each other still join, across a gap of up to two pixels")
    void tilesJoinAcrossASmallGap() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork()
            .horizontal(16, 29, 40)
            .horizontal(32, 47, 40)
            .cog(0, 2)
            .cog(3, 2);

        // Execute
        final CableRoute route = tracer.trace(network, of(20, 40)).orElseThrow();

        // Verify
        assertThat(route.pointAt(0)).isEqualTo(of(16, 40));
        assertThat(route.pointAt(route.size() - 1)).isEqualTo(of(47, 40));
        assertThat(route.size()).as("The gap is bridged pixel by pixel").isEqualTo(32);
        assertThat(route.cogAtStart()).isTrue();
        assertThat(route.cogAtEnd()).isTrue();
        assertThatEachStepIsToANeighbor(route);
    }

    @Test
    @DisplayName("Cable tiles with a gap of three pixels do not join: the cable ends free there")
    void tilesTooFarApartDoNotJoin() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork()
            .horizontal(16, 28, 40)
            .horizontal(32, 47, 40)
            .cog(0, 2);

        // Execute
        final CableRoute route = tracer.trace(network, of(20, 40)).orElseThrow();

        // Verify
        assertThat(route.pointAt(route.size() - 1)).isEqualTo(of(28, 40));
        assertThat(route.cogAtStart()).isTrue();
        assertThat(route.cogAtEnd()).isFalse();
    }

    @Test
    @DisplayName("A cog ends the cable even where cable is drawn under it")
    void aCogEndsTheCableEvenOverCable() {
        // Prepare
        final FakeCableNetwork network = new FakeCableNetwork().horizontal(0, 79, 40).cog(4, 2);

        // Execute
        final CableRoute route = tracer.trace(network, of(20, 40)).orElseThrow();

        // Verify
        assertThat(route.pointAt(route.size() - 1)).isEqualTo(of(63, 40));
        assertThat(route.cogAtEnd()).isTrue();
    }

    private void assertThatEachStepIsToANeighbor(final CableRoute route) {
        for (int index = 1; index < route.size(); index++) {
            final Coordinates from = route.pointAt(index - 1);
            final Coordinates to = route.pointAt(index);
            assertThat(Math.max(Math.abs(to.x() - from.x()), Math.abs(to.y() - from.y())))
                .as("Step %d is to a neighboring pixel", index)
                .isEqualTo(1);
        }
    }

    private String[] steepRisingTop() {
        return steep(8, true);
    }

    private String[] steepRisingBottom() {
        return steep(0, true);
    }

    private String[] steepFallingTop() {
        return steep(0, false);
    }

    private String[] steepFallingBottom() {
        return steep(8, false);
    }

    /**
     * A steep line, two pixels down for each one across, over half a tile: rising from bottom-left to top-right, or
     * falling from top-left to bottom-right, starting {@code firstColumn} px in.
     */
    private String[] steep(final int firstColumn, final boolean rising) {
        final String[] lines = new String[16];
        for (int y = 0; y < 16; y++) {
            final int x = rising ? firstColumn + 7 - y / 2 : firstColumn + y / 2;
            lines[y] = ".".repeat(x) + "#" + ".".repeat(15 - x);
        }
        return lines;
    }

    private Coordinates firstStep(final CableRoute route) {
        return route.pointAt(Math.floorMod(route.startIndex() + route.firstDirection(), route.size()));
    }
}
