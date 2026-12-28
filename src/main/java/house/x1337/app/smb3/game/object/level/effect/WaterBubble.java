package house.x1337.app.smb3.game.object.level.effect;

import lombok.Getter;

/**
 * One bubble rising through water, in level pixels: it rises a pixel per tick for {@value #RISING_COUNTS} of every
 * {@value #CYCLE_COUNTS} counts of its counter and waits for the rest, and wobbles sideways as it is drawn. Its counter
 * starts where it is spawned, so bubbles spawned together do not rise in step. See kb/water.md, "Bubbles".
 */
@Getter
public final class WaterBubble {
    static final int COUNT_MASK = 255;
    static final int CYCLE_COUNTS = 64;
    static final int POP_PROBE_Y = 10;
    static final int RISING_BITS = 48;
    static final int RISING_COUNTS = 48;
    static final int RUNNING_BIT = 128;
    static final int[] WOBBLE = {0, 1, 0, -1};
    static final int WOBBLE_SHIFT = 2;

    private final int x;
    private int y;
    private int count;

    public WaterBubble(final int x, final int y, final int count) {
        this.x = x;
        this.y = y;
        this.count = count;
    }

    /** Moves the bubble on by one tick of play. */
    public void rise() {
        count = ((count + 1) & COUNT_MASK) | RUNNING_BIT;
        if ((count & RISING_BITS) != 0) {
            y--;
        }
    }

    /** @return the sideways offset the bubble is drawn with on this tick */
    public int wobble(final int levelTicks) {
        return WOBBLE[(levelTicks >> WOBBLE_SHIFT) & (WOBBLE.length - 1)];
    }

    /** @return the level pixel row whose tile decides whether the bubble is still in water */
    public int popProbeY() {
        return y + POP_PROBE_Y;
    }
}
