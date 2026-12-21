package house.x1337.app.smb3.game.level.area;

import house.x1337.app.smb3.model.game.MovingArea;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.lang.Math.floorDiv;

/**
 * How far a moving area has gone down, tick by tick: it speeds up towards its top speed, stops at the bottom of its
 * travel, waits (shaking, if it shakes), comes back up the same way, waits again at the top, and starts over. See
 * kb/moving-area.md, "Movement".
 */
public final class MovingAreaMotion {
    static final int SUB_PIXELS = TILE_SPRITE_SIZE;

    private final MovingArea settings;
    /** In sixteenths of a pixel, as the velocity is. */
    private int travelled;
    private int velocity;
    private int pauseCountdown;
    private int ticks;
    private boolean goingDown = true;
    private boolean shakenOff;
    @Getter
    private Limit limitReached;

    public enum Limit {
        HIGHEST,
        LOWEST
    }

    public MovingAreaMotion(final MovingArea settings) {
        this.settings = settings;
    }

    /** Moves on by one tick; {@link #getLimitReached()} tells whether it stopped at an end of its travel on it. */
    public void tick() {
        limitReached = null;
        if (pauseCountdown > 0) {
            pauseCountdown--;
            if (settings.isShake() && (pauseCountdown & 1) == 1) {
                shakenOff = !shakenOff;
            }
            return;
        }
        shakenOff = false;
        travelled += velocity;
        final int bottom = settings.getTravelPixels() * SUB_PIXELS;
        if (goingDown && travelled >= bottom) {
            stopAt(bottom, Limit.LOWEST);
            return;
        }
        if (!goingDown && travelled <= 0) {
            stopAt(0, Limit.HIGHEST);
            return;
        }
        ticks++;
        if (ticks % Math.max(1, settings.getAccelerationFrames()) == 0) {
            final int top = settings.getTopSpeed();
            velocity = goingDown
                ? Math.min(top, velocity + settings.getAcceleration())
                : Math.max(-top, velocity - settings.getAcceleration());
        }
    }

    /**
     * @return how many whole pixels the area is below where it was drawn, the shake included: one pixel back towards
     *     the travel while it shakes at an end
     */
    public int offsetPixels() {
        final int pixels = floorDiv(travelled, SUB_PIXELS);
        if (!shakenOff) {
            return pixels;
        }
        return goingDown ? pixels + 1 : pixels - 1;
    }

    private void stopAt(final int position, final Limit limit) {
        travelled = position;
        velocity = 0;
        ticks = 0;
        goingDown = limit == Limit.HIGHEST;
        pauseCountdown = settings.getPauseFrames();
        limitReached = limit;
    }
}
