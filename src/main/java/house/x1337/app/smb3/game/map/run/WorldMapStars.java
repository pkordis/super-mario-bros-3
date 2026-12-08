package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.abs;

/**
 * The stars of the world intro, in screen pixels: eight stars on a turning circle that grows out of a point near the
 * middle of the screen, then shrinks onto the player while its centre slides there. See kb/world-map-runtime.md,
 * "The world intro".
 *
 * <p>{@link #SINE} is a sine quarter-and-back over 16 steps, scaled to 128; a star's angle runs over
 * {@value #ANGLES} steps, 0 at the top and clockwise.
 */
final class WorldMapStars {
    static final int START_X = 136;
    static final int START_Y = 92;
    static final int RADIUS_STEP = 4;
    static final int WIDEST_RADIUS = 92;
    static final int CLOSING_TICKS = 23;
    static final int STAR_PIXELS = 16;
    private static final int[] START_ANGLES = {20, 16, 12, 8, 4, 0, 28, 24};
    private static final int[] SINE = {0, 24, 48, 71, 90, 106, 118, 125, 128, 125, 118, 106, 90, 71, 48, 24};
    private static final int ANGLES = 32;
    private static final int QUARTER_TURN = 8;
    private static final int HALF_TURN = 16;
    private static final int SINE_SCALE_SHIFT = 7;
    private static final int TURN_STEP = 112;
    private static final int FRAME_STEP = 32;
    private static final int COUNTER_LIMIT = 256;
    private static final int SCREEN_WIDTH = 256;
    private static final int SCREEN_HEIGHT = 240;

    private final int[] angles = START_ANGLES.clone();
    private final Slide slideX;
    private final Slide slideY;
    private int radius;
    private boolean closing;
    private boolean finished;
    private int turnCounter;
    private int frameCounter;
    private int frame;

    WorldMapStars(final Coordinates target) {
        slideX = new Slide(START_X, target.x());
        slideY = new Slide(START_Y, target.y());
    }

    void advance() {
        if (finished) {
            return;
        }
        if (!closing) {
            if (radius + RADIUS_STEP <= WIDEST_RADIUS) {
                radius += RADIUS_STEP;
                turn();
                return;
            }
            closing = true;
        }
        slideX.move();
        slideY.move();
        radius -= RADIUS_STEP;
        if (radius == 0) {
            finished = true;
            return;
        }
        turn();
    }

    boolean isFinished() {
        return finished;
    }

    int getFrame() {
        return frame;
    }

    Coordinates getCentre() {
        return of(slideX.position, slideY.position);
    }

    /** @return the top left corner of each star on the screen; a star off the screen is left out */
    List<Coordinates> positions() {
        final List<Coordinates> positions = new ArrayList<>();
        if (finished || radius == 0) {
            return positions;
        }
        for (final int angle : angles) {
            final int offsetX = SINE[angle % HALF_TURN] * radius >> SINE_SCALE_SHIFT;
            final int offsetY = SINE[(angle + QUARTER_TURN) % HALF_TURN] * radius >> SINE_SCALE_SHIFT;
            final int x = angle >= HALF_TURN ? slideX.position - offsetX : slideX.position + offsetX;
            final boolean upper = angle < QUARTER_TURN || angle >= ANGLES - QUARTER_TURN;
            final int y = upper ? slideY.position - offsetY : slideY.position + offsetY;
            if (x >= 0 && x + STAR_PIXELS <= SCREEN_WIDTH && y >= 0 && y < SCREEN_HEIGHT) {
                positions.add(of(x, y));
            }
        }
        return positions;
    }

    private void turn() {
        frameCounter += FRAME_STEP;
        if (frameCounter >= COUNTER_LIMIT) {
            frameCounter -= COUNTER_LIMIT;
            frame ^= 1;
        }
        turnCounter += TURN_STEP;
        if (turnCounter >= COUNTER_LIMIT) {
            turnCounter -= COUNTER_LIMIT;
            for (int star = 0; star < angles.length; star++) {
                angles[star] = (angles[star] + 1) % ANGLES;
            }
        }
    }

    /** One axis of the center's slide: the distance split into {@value #CLOSING_TICKS} near-even moves. */
    private static final class Slide {
        private final int target;
        private final int move;
        private int longerMoves;
        private int position;

        private Slide(
            final int start,
            final int target
        ) {
            this.position = start;
            this.target = target;
            final int distance = abs(target - start);
            this.move = distance / CLOSING_TICKS;
            this.longerMoves = distance % CLOSING_TICKS;
        }

        private void move() {
            final int step = longerMoves-- > 0 ? move + 1 : move;
            position += position >= target ? -step : step;
        }
    }
}
