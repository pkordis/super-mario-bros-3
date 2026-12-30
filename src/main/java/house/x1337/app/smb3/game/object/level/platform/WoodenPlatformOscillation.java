package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.enumeration.Axis;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;

/**
 * A wooden platform's back-and-forth motion along one axis. From rest it speeds up by a sixteenth of a pixel every
 * other tick to {@value #TOP_SPEED} sixteenths a tick, holds that speed for its full-speed ticks, then slows down the
 * same way, through a standstill at the far end of its travel, and speeds up back. It sets off left or up. See
 * kb/wooden-platform.md, "Oscillating platforms".
 */
final class WoodenPlatformOscillation {
    static final int TOP_SPEED = 16;

    private final Axis axis;
    private final int fullSpeedTicks;
    private int speed;
    private int direction = -1;
    private int ticksBeforeNextStep;

    WoodenPlatformOscillation(final Axis axis, final int fullSpeedTicks) {
        this.axis = axis;
        this.fullSpeedTicks = fullSpeedTicks;
    }

    /** Advances the motion one tick and returns the velocity to move by on it. */
    FixedPointVelocity nextVelocity() {
        if (ticksBeforeNextStep > 0) {
            ticksBeforeNextStep--;
        } else {
            speed += direction;
            if (speed == direction * TOP_SPEED) {
                direction = -direction;
                ticksBeforeNextStep = fullSpeedTicks - 1;
            } else {
                ticksBeforeNextStep = 1;
            }
        }
        return axis == Axis.X ? new FixedPointVelocity(speed, 0) : new FixedPointVelocity(0, speed);
    }
}
