package house.x1337.app.smb3.game.bonus.spade;

import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.game.bonus.spade.RoulettePicture.FLOWER;
import static house.x1337.app.smb3.game.bonus.spade.RoulettePicture.MUSHROOM;
import static house.x1337.app.smb3.game.bonus.spade.RoulettePicture.STAR;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.BOUNCING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.DONE;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.LOCKING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.SLOWING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.SPINNING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.WAITING;
import static java.lang.Math.abs;
import static java.lang.Math.floorMod;

/**
 * One of the roulette's three bands: a strip of {@link #SLOTS} pictures, {@value #SLOT_WIDTH} pixels apart, scrolled
 * round by its speed until it is stopped, then slowed, caught on the next picture, bounced and settled. See
 * kb/spade-game.md, "The roulette".
 *
 * <p>Positions and speeds are in sixteenths of a pixel. A band is slowed by {@value #SLOW_DOWN} a tick until its speed
 * is {@value #CATCHING_SPEED} or less either way, then caught where the strip is within the first pixels of a picture's
 * slot ({@link #LOCK_WINDOW}).
 */
@Getter
public final class RouletteBand {
    public static final int STRIP_WIDTH = 512;
    public static final int SLOT_WIDTH = 128;
    public static final int SUB_PIXELS = 16;
    static final List<RoulettePicture> SLOTS = List.of(MUSHROOM, FLOWER, MUSHROOM, STAR);
    static final int SLOW_DOWN = 2;
    static final int CATCHING_SPEED = 63;
    static final int LOCK_WINDOW = 124;
    static final int BOUNCE_TICKS = 18;
    static final int BOUNCE_SPEED = 16;
    static final int BOUNCE_HALF_PERIOD = 4;

    private int position;
    private int speed;
    private RouletteBandState state = SPINNING;
    private int stopCount;
    private RoulettePicture picture;

    public RouletteBand(final int speed) {
        this.speed = speed;
    }

    /** @return how far the strip has scrolled, in whole pixels from 0 to {@value #STRIP_WIDTH} - 1 */
    public int getPixel() {
        return position / SUB_PIXELS;
    }

    /** Starts the band's stop: it spins on for {@code delay} ticks, then slows down. */
    void stop(final int delay) {
        state = WAITING;
        stopCount = delay;
    }

    RouletteBandTick tick() {
        if (stopCount > 0) {
            stopCount--;
        }
        return switch (state) {
            case SPINNING -> move();
            case WAITING -> {
                if (stopCount == 0) {
                    state = SLOWING;
                }
                yield move();
            }
            case SLOWING -> slow();
            case LOCKING -> catchTheLock();
            case BOUNCING -> bounce();
            case DONE -> RouletteBandTick.IDLE;
        };
    }

    private RouletteBandTick slow() {
        if (abs(speed) <= CATCHING_SPEED) {
            state = LOCKING;
        } else {
            speed += speed < 0 ? SLOW_DOWN : -SLOW_DOWN;
        }
        return move();
    }

    private RouletteBandTick catchTheLock() {
        if ((getPixel() & LOCK_WINDOW) != 0) {
            return move();
        }
        stopCount = BOUNCE_TICKS;
        snapToTheNearestSlot();
        state = BOUNCING;
        move();
        return RouletteBandTick.HIT_THE_LOCK;
    }

    private RouletteBandTick bounce() {
        if (stopCount != 0) {
            speed = (stopCount & BOUNCE_HALF_PERIOD) != 0 ? BOUNCE_SPEED : -BOUNCE_SPEED;
            return move();
        }
        snapToTheNearestSlot();
        picture = SLOTS.get(getPixel() / SLOT_WIDTH % SLOTS.size());
        state = DONE;
        return RouletteBandTick.SETTLED;
    }

    /** Puts the band on the slot it is closest to, keeping its fraction of a pixel. */
    private void snapToTheNearestSlot() {
        final int fraction = position % SUB_PIXELS;
        final int pixel = (getPixel() + SLOT_WIDTH / 4) / SLOT_WIDTH * SLOT_WIDTH % STRIP_WIDTH;
        position = pixel * SUB_PIXELS + fraction;
    }

    private RouletteBandTick move() {
        position = floorMod(position + speed, STRIP_WIDTH * SUB_PIXELS);
        return RouletteBandTick.MOVED;
    }
}
