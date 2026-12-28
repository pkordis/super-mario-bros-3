package house.x1337.app.smb3.game.object.level.water;

import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.effect.SplashMotionManager;
import house.x1337.app.smb3.game.object.level.effect.WaterBubbleMotionManager;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.lang.Math.floor;
import static java.lang.Math.max;

/**
 * An object that moves through water: it sinks and rises slowly there, and splashes going in and out. Moving any way
 * but walking, it covers half the ground it would in the air. Velocities are in 1/16 px per tick. See kb/water.md,
 * "Objects in water".
 */
public interface WaterDetectingObject extends ActiveLevelObject {
    int BUBBLE_X_OFFSET = 4;
    int BUBBLE_Y_OFFSET = 6;
    int GRAVITY_IN_WATER_FIXED_POINT = 1;
    int MAX_FALL_IN_WATER_FIXED_POINT = 16;
    int MAX_RISE_IN_WATER_FIXED_POINT = -24;
    int PROBE_X = 8;
    int PROBE_Y = 4;

    WaterContact getWaterContact();

    default boolean isInWater() {
        return getWaterContact().isInWater();
    }

    /**
     * Probes for water where the object now is, once it has moved this tick. Going in or out stops a fall at the
     * surface and makes a splash, unless the object is partly off the screen; one coming down also throws up a
     * bubble.
     */
    default void detectWater() {
        final PixelPosition position = getPosition();
        final boolean splashed = getWaterContact().update(
            getCollisionGrid().probeWater(position.x() + PROBE_X, position.y() + PROBE_Y)
        );
        if (!splashed) {
            return;
        }
        if (getVelocity().descending()) {
            setVelocity(getVelocity().withY(0));
        }
        if (!isWithinTheScreen()) {
            return;
        }
        getBean(SplashMotionManager.class).splashObjectInWater(getGameEngine(), position.x(), position.y());
        if (getVelocity().descending()) {
            getBean(WaterBubbleMotionManager.class).spawnObjectBubble(
                getGameEngine(),
                (int) floor(position.x()) + BUBBLE_X_OFFSET,
                (int) floor(position.y()) + BUBBLE_Y_OFFSET
            );
        }
    }

    /** Gravity for one tick: slower in water, where the rise is held back too. */
    default FixedPointVelocity fallingThroughWater(
        final FixedPointVelocity velocity,
        final int gravity,
        final int maxFall
    ) {
        if (!isInWater()) {
            return velocity.falling(gravity, maxFall);
        }
        return velocity
            .withY(max(velocity.y(), MAX_RISE_IN_WATER_FIXED_POINT))
            .falling(GRAVITY_IN_WATER_FIXED_POINT, MAX_FALL_IN_WATER_FIXED_POINT);
    }

    /** The velocity a step that is not a walk moves the object by: half its horizontal speed in water. */
    default FixedPointVelocity stepThroughWater(final FixedPointVelocity velocity) {
        return isInWater() ? velocity.withX(velocity.x() >> 1) : velocity;
    }

    private boolean isWithinTheScreen() {
        final AxisAlignedBoundingBox screen = getGameEngine().getCameraState().getActiveObjectRegion(0);
        final AxisAlignedBoundingBox bounds = getBounds();
        return bounds.left() >= screen.left() && bounds.right() <= screen.right()
            && bounds.top() >= screen.top() && bounds.bottom() <= screen.bottom();
    }
}
