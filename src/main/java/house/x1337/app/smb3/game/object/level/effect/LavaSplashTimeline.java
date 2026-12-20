package house.x1337.app.smb3.game.object.level.effect;

import lombok.Getter;

/**
 * The course of a splash, tick by tick: it grows through three pictures, then breaks into two halves of droplets that
 * drift apart and sink, sparkling, until its count reaches {@value #END_COUNT}. The count goes up by one on every tick
 * and by one more on every other tick. See kb/fortress.md, "The Podoboo".
 */
@Getter
public final class LavaSplashTimeline {
    static final int COUNT_PER_PICTURE_SHIFT = 3;
    static final int DROPLET_PICTURE = 3;
    static final int END_COUNT = 48;
    static final int SPREAD_MASK = 3;
    static final int SPARKLE_PERIOD_BIT = 2;

    private int count = 1;
    private int sunkPixels;
    private boolean over;

    /** Moves the splash on by one tick of the level's frame counter. */
    public void advance(final int levelTicks) {
        if (over) {
            return;
        }
        count += (levelTicks & 1) == 0 ? 1 : 2;
        if (count >= END_COUNT) {
            over = true;
            return;
        }
        if (isBrokenIntoDroplets() && (levelTicks & 1) == 0) {
            sunkPixels++;
        }
    }

    /** @return 0 to 2 while it grows, {@value #DROPLET_PICTURE} once it has broken into droplets */
    public int pictureIndex() {
        return Math.min(count >> COUNT_PER_PICTURE_SHIFT, DROPLET_PICTURE);
    }

    public boolean isBrokenIntoDroplets() {
        return pictureIndex() == DROPLET_PICTURE;
    }

    /** @return how many pixels each half of droplets has drifted out to its side */
    public int spreadPixels() {
        return isBrokenIntoDroplets()
            ? ((count - (DROPLET_PICTURE << COUNT_PER_PICTURE_SHIFT)) >> COUNT_PER_PICTURE_SHIFT) & SPREAD_MASK
            : 0;
    }

    /** @return whether the droplets show their sparkle, upside down and recolored, on this tick */
    public boolean isSparkling(final int levelTicks) {
        return isBrokenIntoDroplets() && (levelTicks & SPARKLE_PERIOD_BIT) == 0;
    }
}
