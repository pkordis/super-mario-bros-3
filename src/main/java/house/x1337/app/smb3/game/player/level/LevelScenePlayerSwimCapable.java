package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.enumeration.WaterProbe;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.object.level.effect.SplashMotionManager;
import house.x1337.app.smb3.game.object.level.effect.WaterBubbleMotionManager;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SWIMMING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.LEFT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.WaterProbe.OPEN;
import static house.x1337.app.smb3.enumeration.WaterProbe.SOLID;
import static house.x1337.app.smb3.enumeration.WaterProbe.WATER;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEFT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RIGHT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_UP;
import static java.lang.Math.abs;
import static java.lang.Math.clamp;
import static java.lang.Math.floor;
import static java.lang.Math.max;
import static java.lang.Math.min;

/**
 * The player in water: going in and out of it, swimming, the splash, and the bubbles breathed out. See kb/water.md.
 *
 * <p>Speeds are in pixels per tick and accelerations in 1/256 px per tick per tick.
 */
public interface LevelScenePlayerSwimCapable extends LevelScenePlayerDataAware {
    int BREATH_MASK_IDLE = 127;
    int BREATH_MASK_SWIMMING = 63;
    int BREATH_Y_OFFSET = 4;
    int BREATH_X_OFFSET_FACING_RIGHT = 11;
    int FEET_PROBE_Y = 32;
    int PROBE_X = 8;
    int SMALL_BREATH_Y_OFFSET = 8;
    int SMALL_OR_DUCKING_SPLASH_Y_OFFSET = 10;
    int SPLASH_SCREEN_LIMIT_PIXELS = 184;
    int[] SPLASH_BUBBLE_X_OFFSETS = {0, 4, 11};
    int[] SPLASH_BUBBLE_Y_OFFSETS = {16, 22, 19};
    int SURFACE_DAMPING_MASK = 7;
    int SINK_TICK_BIT = 2;
    double FLOOR_ACCELERATION = 16.0;
    double FLOOR_FRICTION = 13.0;
    double FLOOR_SKID = 16.0;
    double FLOOR_TOP_SPEED = 0.5;
    double STROKE_Y_VELOCITY = -2.0;
    double SURFACE_EXIT_Y_VELOCITY = -3.25;
    double SURFACE_RISE_CAP = -0.75;
    double SWIM_ACCELERATION = 3.0;
    double SWIM_FRICTION = 2.0;
    double SWIM_GRAVITY = 1.0 / 16;
    double SWIM_MAX_Y_VELOCITY = 2.0;
    double SWIM_SKID = 8.0;
    double SWIM_TOP_SPEED = 1.5;

    default boolean isInWater() {
        return getRuntimeState().isInWater();
    }

    /**
     * Puts the player in or out of water from what is at their head, and at their feet while swimming, before they
     * move this tick. At the surface a swimmer only bobs: strokes are dropped and the rise is held back, until Up and
     * the jump key are held together, which leaps out.
     *
     * @param heightOffset how far below the player's top their head is probed
     */
    default void updateWaterState(
        final StaticEnvironmentCollisionGrid collisionGrid,
        final PlayerInputHandler inputHandler,
        final int heightOffset
    ) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        final double x = position.getX() + PROBE_X;
        final WaterProbe head = collisionGrid.probeWater(x, position.getY() + heightOffset);
        if (head == WATER) {
            if (!runtimeState.isInWater()) {
                setInWater(true);
            }
            return;
        }
        if (!runtimeState.isInWater()) {
            return;
        }
        if (!runtimeState.isInAir()) {
            if (head != SOLID) {
                setInWater(false);
            }
            return;
        }
        if (head == OPEN && position.getDY() < 0) {
            bobAtTheSurface(inputHandler);
            return;
        }
        if (collisionGrid.probeWater(x, position.getY() + FEET_PROBE_Y) == OPEN) {
            setInWater(false);
            return;
        }
        if (head == OPEN) {
            bobAtTheSurface(inputHandler);
        }
    }

    private void bobAtTheSurface(final PlayerInputHandler inputHandler) {
        final PlayerPosition position = getPosition();
        position.setDY(max(position.getDY(), SURFACE_RISE_CAP));
        if ((levelTicks() & SURFACE_DAMPING_MASK) == 0) {
            position.addToDY(SWIM_GRAVITY);
        }
        inputHandler.consumePress(HANDLER_JUMP);
        if (inputHandler.isActive(HANDLER_UP) && inputHandler.isActive(HANDLER_JUMP)) {
            position.setDY(SURFACE_EXIT_Y_VELOCITY);
            setInWater(false);
        }
    }

    /** Goes in or out of water, with a splash. */
    private void setInWater(final boolean inWater) {
        getRuntimeState().setInWater(inWater);
        splash();
    }

    /**
     * The splash of going in or out: nothing at all low on the screen. Coming in from above stops the player at the
     * surface and throws up bubbles.
     */
    private void splash() {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        final double screenY = position.getY() - getGameEngine().getCameraState().getActiveObjectRegion(0).top();
        if (screenY >= SPLASH_SCREEN_LIMIT_PIXELS) {
            return;
        }
        if (runtimeState.getSplashDisabledCountdown() == 0) {
            final int bandOffset = isSmall() || runtimeState.isDucking() ? SMALL_OR_DUCKING_SPLASH_Y_OFFSET : 0;
            getBean(SplashMotionManager.class)
                .splashPlayerInWater(getGameEngine(), position.getX(), position.getY() + bandOffset);
        }
        if (position.getDY() < 0) {
            return;
        }
        position.setDY(0);
        if (runtimeState.isInAir()) {
            position.setDX(0);
        }
        final WaterBubbleMotionManager bubbles = getBean(WaterBubbleMotionManager.class);
        final int left = (int) floor(position.getX());
        final int top = (int) floor(position.getY());
        for (int slot = SPLASH_BUBBLE_X_OFFSETS.length - 1; slot >= 0; slot--) {
            bubbles.spawnPlayerBubbleIn(
                getGameEngine(),
                slot,
                left + SPLASH_BUBBLE_X_OFFSETS[slot],
                top + SPLASH_BUBBLE_Y_OFFSETS[slot]
            );
        }
    }

    /** Breathes a bubble out every so often, more often while swimming. */
    default void breatheOut(final PlayerInputHandler inputHandler) {
        final boolean swimming = inputHandler.isActive(HANDLER_JUMP)
            || inputHandler.isActive(HANDLER_LEFT)
            || inputHandler.isActive(HANDLER_RIGHT);
        if ((levelTicks() & (swimming ? BREATH_MASK_SWIMMING : BREATH_MASK_IDLE)) != 0) {
            return;
        }
        final PlayerPosition position = getPosition();
        final int y = (int) floor(position.getY()) + (isSmall() ? SMALL_BREATH_Y_OFFSET : 0) + BREATH_Y_OFFSET;
        final int x = (int) floor(position.getX())
            + (getOrientation().getHorizontal() == RIGHT ? BREATH_X_OFFSET_FACING_RIGHT : 0);
        getBean(WaterBubbleMotionManager.class).spawnPlayerBubble(getGameEngine(), x, y);
    }

    /**
     * Left and right in water: the run key does nothing, a swimmer slows down whenever no direction is held, and the
     * pool floor is slower still.
     */
    default void handleUnderwaterHorizontalMovement(final PlayerInputHandler inputHandler) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        final boolean rawLeft = inputHandler.isActive(HANDLER_LEFT);
        final boolean rawRight = inputHandler.isActive(HANDLER_RIGHT);
        boolean inputLeft = rawLeft && !rawRight;
        boolean inputRight = rawRight && !rawLeft;
        if (runtimeState.isDucking() && !runtimeState.isInAir()) {
            inputLeft = false;
            inputRight = false;
        }
        if (runtimeState.getPlayerTailAttackCountdown() == 0) {
            if (inputLeft) {
                getOrientation().setHorizontal(LEFT);
            } else if (inputRight) {
                getOrientation().setHorizontal(RIGHT);
            }
        }

        final boolean swimming = runtimeState.isInAir();
        final double topSpeed = swimming ? SWIM_TOP_SPEED : FLOOR_TOP_SPEED;
        final double friction = (swimming ? SWIM_FRICTION : FLOOR_FRICTION) / 256.0;
        final double acceleration = (swimming ? SWIM_ACCELERATION : FLOOR_ACCELERATION) / 256.0;
        final double skid = (swimming ? SWIM_SKID : FLOOR_SKID) / 256.0;
        final double dx = position.getDX();
        final int direction = inputLeft ? -1 : inputRight ? 1 : 0;
        if (direction == 0) {
            position.setDX(dx > 0 ? max(0, dx - friction) : min(0, dx + friction));
        } else if ((dx > 0 && direction < 0) || (dx < 0 && direction > 0)) {
            position.addToDX(direction * skid);
        } else if (abs(dx) < topSpeed) {
            position.setDX(clamp(dx + direction * acceleration, -topSpeed, topSpeed));
        } else if (abs(dx) > topSpeed) {
            final double slowed = dx - direction * friction;
            position.setDX(abs(slowed) < topSpeed ? direction * topSpeed : slowed);
        }
    }

    /**
     * Up and down in water: each press of the jump key is a stroke, which lifts a player off the pool floor. A swimmer
     * slows on the way up and sinks slowly.
     */
    default void handleSwimVerticalMovement(final PlayerInputHandler inputHandler) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        final boolean stroke = inputHandler.consumePress(HANDLER_JUMP);
        runtimeState.setSwimStroked(stroke);
        if (stroke) {
            getSoundPlayer().play(ENEMY_STOMP);
            if (runtimeState.isInAir()) {
                position.addToDY(STROKE_Y_VELOCITY);
            } else {
                runtimeState.setTo(SWIMMING);
                position.setDY(STROKE_Y_VELOCITY);
            }
        }
        if (runtimeState.isInAir()) {
            if (position.getDY() < 0) {
                position.addToDY(SWIM_GRAVITY);
            } else if ((levelTicks() & SINK_TICK_BIT) == 0) {
                position.addToDY(SWIM_GRAVITY);
            }
            position.setDY(clamp(position.getDY(), -SWIM_MAX_Y_VELOCITY, SWIM_MAX_Y_VELOCITY));
        }
        trackVerticalOrientation();
    }

    /** What water takes away on each tick in it: the kill chain and the star's somersault. */
    default void applyWaterRestrictions() {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        runtimeState.setKillTally(0);
        runtimeState.setAirFlipping(false);
    }

    /** Counts down the ticks after a block bump or a pipe during which going in or out of water shows no splash. */
    default void tickSplashDisabledCountdown() {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        if (runtimeState.getSplashDisabledCountdown() > 0) {
            runtimeState.setSplashDisabledCountdown(runtimeState.getSplashDisabledCountdown() - 1);
        }
    }

    private int levelTicks() {
        return getGameEngine().getLevelFrameCounter().getTicks();
    }
}
