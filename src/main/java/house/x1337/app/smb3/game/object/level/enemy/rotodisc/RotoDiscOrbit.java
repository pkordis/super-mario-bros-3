package house.x1337.app.smb3.game.object.level.enemy.rotodisc;

import house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static java.lang.Math.floorDiv;

/**
 * Where a Roto-Disc is on its way round the pivot, as the disc's top-left relative to the pivot tile's top-left. Each
 * axis's speed swings between {@value #SPEED_LIMIT} and minus that, by {@value #SPEED_STEP} every other tick, a
 * quarter turn apart, which traces a circle of about 50 px in 160 ticks. It starts due west of the pivot. Speeds and
 * positions are in sixteenths of a pixel. See kb/fortress.md, "The Roto-Disc".
 */
@Getter
public final class RotoDiscOrbit {
    static final int CLOCK_WISE_START_Y = 3;
    static final int COUNTER_CLOCK_WISE_START_Y = -2;
    static final int SPEED_LIMIT = 40;
    static final int SPEED_STEP = 2;
    static final int START_X = -48;

    private final Axis horizontal;
    private final Axis vertical;
    private int ticks;

    public RotoDiscOrbit(final RotoDiscDirection direction) {
        final boolean clockWise = direction == CLOCK_WISE;
        horizontal = new Axis(START_X * TILE_SPRITE_SIZE, 0);
        vertical = new Axis(
            (clockWise ? CLOCK_WISE_START_Y : COUNTER_CLOCK_WISE_START_Y) * TILE_SPRITE_SIZE,
            clockWise ? -SPEED_LIMIT : SPEED_LIMIT
        );
    }

    /** Moves the disc on by one tick. */
    public void advance() {
        horizontal.move();
        vertical.move();
        ticks++;
        if ((ticks & 1) == 0) {
            horizontal.swing();
            vertical.swing();
        }
    }

    /** @return the disc's left, in whole pixels right of the pivot tile's left */
    public int offsetX() {
        return horizontal.wholePixels();
    }

    /** @return the disc's top, in whole pixels below the pivot tile's top */
    public int offsetY() {
        return vertical.wholePixels();
    }

    private static final class Axis {
        private int position;
        private int speed;
        private boolean slowingDown;

        private Axis(final int position, final int speed) {
            this.position = position;
            this.speed = speed;
        }

        private void move() {
            position += speed;
        }

        private void swing() {
            if (speed == (slowingDown ? -SPEED_LIMIT : SPEED_LIMIT)) {
                slowingDown = !slowingDown;
            }
            speed += slowingDown ? -SPEED_STEP : SPEED_STEP;
        }

        private int wholePixels() {
            return floorDiv(position, TILE_SPRITE_SIZE);
        }
    }
}
