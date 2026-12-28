package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.GameConstants;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;

import static house.x1337.app.smb3.GameConstants.*;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.LEFT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.DOWN;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.SUSTAINED;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.UP;
import static house.x1337.app.smb3.enumeration.SoundEffect.JUMP;
import static house.x1337.app.smb3.enumeration.SoundEffect.TAIL_WAG;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEFT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RIGHT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;
import static house.x1337.app.smb3.model.game.player.PlayerRuntimeState.SPLASH_DISABLED_AFTER_BLOCK_TICKS;
import static house.x1337.app.smb3.model.game.player.PlayerRuntimeState.TURN_AROUND_FACE_TICKS;
import static java.lang.Math.abs;
import static java.lang.Math.clamp;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;
import static java.lang.Math.floorMod;
import static java.lang.Math.min;

public interface LevelScenePlayerMoveCapable extends LevelScenePlayerDataAware {
    int[] CLINGING_TOP_SPEEDS = {22, 21, 20, 19, 18, 17, 16, 15, 14, 13};
    int[] CLINGING_JUMP_CUT_SPEEDS = {48, 50, 52, 54, 54, 54};
    double CLINGING_JUMP_CUT_Y_VELOCITY = 2.0;
    /**
     * Pushes the player down and off the ground after their head or tail made a block bounce. A block bounced by a
     * kicked object does not push anyone.
     */
    default void bounceOffBumpedBlock() {
        getPosition().setDY(PLAYER_BLOCK_BUMP_Y_VELOCITY);
        getRuntimeState().setSplashDisabledCountdown(SPLASH_DISABLED_AFTER_BLOCK_TICKS);
        if (!getRuntimeState().isInAir()) {
            getRuntimeState().fall();
        }
    }

    /** Throws the player up off the block bumped from below under their feet. */
    default void getBumpedFromBelow() {
        getPosition().setDY(PLAYER_BUMPED_FROM_BELOW_Y_VELOCITY);
        if (!getRuntimeState().isInAir()) {
            getRuntimeState().setTo(JUMPING);
        }
    }

    /** Sends the player away from the side of a block they bumped, whatever their horizontal speed was. */
    default void pushOffBumpedBlockSide(final BlockBounceDirection away) {
        getPosition().setDX(away == BlockBounceDirection.RIGHT
            ? PLAYER_BLOCK_SIDE_PUSH_X_VELOCITY
            : -PLAYER_BLOCK_SIDE_PUSH_X_VELOCITY);
    }

    /** Moves the player to the first pixel of the tile column they are in, or to its last from its right half. */
    default void alignToTheTileEdge() {
        final PlayerPosition position = getPosition();
        final int x = (int) floor(position.getX());
        final int columnLeft = floorDiv(x, TILE_SPRITE_SIZE) * TILE_SPRITE_SIZE;
        final boolean rightHalf = floorMod(x, TILE_SPRITE_SIZE) >= TILE_SPRITE_SIZE / 2;
        position.setX(rightHalf ? columnLeft + TILE_SPRITE_SIZE - 1 : columnLeft);
    }

    default void handleHorizontalMovement(final PlayerInputHandler inputHandler) {
        final boolean rawLeft = inputHandler.isActive(HANDLER_LEFT);
        final boolean rawRight = inputHandler.isActive(HANDLER_RIGHT);
        final boolean inputRun = inputHandler.isActive(HANDLER_RUN);
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerOrientation orientation = getOrientation();
        final PlayerPosition position = getPosition();

        // Cancel simultaneous L+R — a D-pad cannot physically produce this combination; on
        // keyboard/gamepad we treat it as no directional input.
        boolean inputLeft = rawLeft && !rawRight;
        boolean inputRight = rawRight && !rawLeft;

        // Suppress directional acceleration while ducking on the ground —
        // the player should decelerate to a stop via friction only. When
        // duck-jumping (ducking flag set + in air), air control is NOT
        // suppressed (horizontal control runs normally in air
        // regardless of the ducking flag).
        if (runtimeState.isDucking() && !runtimeState.isInAir()) {
            inputLeft = false;
            inputRight = false;
        }

        // Update facing orientation from pad input — the sprite always faces the pressed direction,
        // including during a skid (the facing is set directly from the held direction regardless of
        // velocity direction).
        //
        // Except during a tail attack, which skips the facing update outright for the whole countdown,
        // before the pad is even read. The swing owns the facing while it runs: the tail animation mirrors
        // the sprite partway through and mirrors it back at the end, and a held direction overwriting the
        // facing in between would both cancel that spin and drag the tail's hitbox onto the wrong side
        // mid-swing. Acceleration is deliberately left running — the skip covers the facing store only.
        final boolean tailAttacking = runtimeState.getPlayerTailAttackCountdown() > 0;
        if (!tailAttacking) {
            final PlayerOrientationHorizontal facingBefore = orientation.getHorizontal();
            if (inputLeft) {
                orientation.setHorizontal(LEFT);
            } else if (inputRight) {
                orientation.setHorizontal(RIGHT);
            }
            // Turning around with something in your hands briefly faces the camera (while carrying, a
            // facing that differs from last tick's arms the turn-around face timer). Armed here because
            // this is the only place the facing is written, so "changed since last tick" and "changed
            // by this store" are the same question.
            if (runtimeState.isCarrying() && orientation.getHorizontal() != facingBefore) {
                runtimeState.setTurnAroundFaceCounter(TURN_AROUND_FACE_TICKS);
            }
        }

        // Determine top speed. Uphill caps it lower whatever the P-meter says.
        double topSpeed = PLAYER_TOP_WALK_SPEED;
        if (inputRun) {
            topSpeed = PLAYER_TOP_RUN_SPEED;
            if (getPlayerData().getPlayerPower() >= PMETER_LEVELS) {
                topSpeed = PLAYER_TOP_POWER_SPEED;
            }
        }
        if (runtimeState.isWalkingUphill(position.getDX())) {
            topSpeed = inputRun ? PLAYER_TOP_UPHILL_RUN_SPEED : PLAYER_TOP_UPHILL_WALK_SPEED;
        }
        if (runtimeState.getMiniGoombasClinging() > 0 && !runtimeState.isInAir()) {
            topSpeed = clingingTopSpeed(runtimeState.getMiniGoombasClinging());
        }

        final double accelerationFriction = isLarge() ? 14.0 : 10.0;
        final double accelerationSkid = 32.0;
        final double accelerationNormal = 14.0;

        final int hitDir = inputLeft ? -1 : inputRight ? 1 : 0;
        if (hitDir == 0) {
            if (!runtimeState.isInAir()) {
                if (position.getDX() < 0) {
                    position.addToDX(accelerationFriction / 256.0);
                    if (position.getDX() > 0) {
                        position.setDX(0);
                    }
                } else if (position.getDX() > 0) {
                    position.subtractFromDX(accelerationFriction / 256.0);
                    if (position.getDX() < 0) {
                        position.setDX(0);
                    }
                }
            }
        } else {
            final double absDX = abs(position.getDX());
            if ((position.getDX() > 0 && hitDir < 0) || (position.getDX() < 0 && hitDir > 0)) {
                // Skidding
                position.addToDX(hitDir * accelerationSkid / 256.0);
            } else if (absDX < topSpeed) {
                position.addToDX(hitDir * accelerationNormal / 256.0);
                if (abs(position.getDX()) > topSpeed) {
                    position.setDX(hitDir * topSpeed);
                }
            } else if (absDX > topSpeed) {
                if (!runtimeState.isInAir()) {
                    position.subtractFromDX(hitDir * accelerationFriction / 256.0);
                    if (abs(position.getDX()) < topSpeed) {
                        position.setDX(hitDir * topSpeed);
                    }
                }
            }
        }
    }

    /** The top speed on the ground with this many mini-goombas clinging, whether walking or running. */
    default double clingingTopSpeed(final int clinging) {
        return CLINGING_TOP_SPEEDS[clamp(clinging, 1, CLINGING_TOP_SPEEDS.length) - 1] / (double) TILE_SPRITE_SIZE;
    }

    /** Clinging mini-goombas end a rise as soon as it has slowed to a crawl: the player is sent back down. */
    default void cutJumpShortWhileClinging() {
        final int clinging = getRuntimeState().getMiniGoombasClinging();
        final PlayerPosition position = getPosition();
        if (clinging == 0 || position.getDY() >= 0) {
            return;
        }
        final int cutSpeed = CLINGING_JUMP_CUT_SPEEDS[min(clinging >> 1, CLINGING_JUMP_CUT_SPEEDS.length - 1)];
        if (position.getDY() >= -cutSpeed / (double) TILE_SPRITE_SIZE) {
            position.setDY(CLINGING_JUMP_CUT_Y_VELOCITY);
        }
    }

    default void handleVerticalMovement(final PlayerInputHandler inputHandler) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerOrientation orientation = getOrientation();
        final PlayerPosition position = getPosition();
        final boolean jumpPressed = inputHandler.consumePress(HANDLER_JUMP);
        if (jumpPressed) {
            runtimeState.registerShakeInput();
        }
        // A press while riding a note block boosts its launch instead of jumping or wagging
        if (jumpPressed && runtimeState.isRidingNoteBlock()) {
            runtimeState.setNoteBlockBoosted(true);
        }
        final boolean jumpHit = jumpPressed && !runtimeState.isRidingNoteBlock();
        final boolean jumpHeld = inputHandler.isActive(HANDLER_JUMP);

        if (jumpHit) {
            if (!runtimeState.isInAir()) {
                final int dx = min(3, (int) floor(abs(position.getDX())));
                position.setDY(JUMP_FORCE[dx]);
                runtimeState.setTo(JUMPING);
                runtimeState.setPlayerWagCount(0);
                runtimeState.setAirFlipping(
                    runtimeState.isStarInvincible()
                        && !isSmall()
                        && !runtimeState.isCarrying()
                        && getPlayerData().getPlayerPower() < PMETER_LEVELS
                );
                getSoundPlayer().play(JUMP);
                // Full P-meter launch grants flyTime to ALL suits (the flight
                // time is set before the suit's abilities are checked). For large suits this
                // enables actual flight/wag Y-effects; for small Mario flyTime
                // > 0 is used only as a visual cue to show the fast jump/fall pose.
                if (getPlayerData().getPlayerPower() >= PMETER_LEVELS
                    && runtimeState.getPlayerFlyTime() <= 0) {
                    runtimeState.setPlayerFlyTime(GameConstants.FLY_TIME);
                }
            } else if (hasTail()) {
                // Mid-air A press: tail wag (raccoon/tanooki only; big Mario is
                // tailless and small Mario cannot, so both skip this).
                runtimeState.setPlayerWagCount(GameConstants.WAG_COUNT);
                getSoundPlayer().play(TAIL_WAG);
            }
        }

        if (runtimeState.isInAir()) {
            // Holding the jump slows the rise, except straight after a note block launch, until it is slow anyway
            final boolean risingFast = position.getDY() < -2;
            if (!risingFast) {
                runtimeState.setSlowGravityBlocked(false);
            }
            if (risingFast && jumpHeld && !runtimeState.isSlowGravityBlocked()) {
                position.addToDY(GRAVITY_SLOW / TILE_SPRITE_SIZE);
            } else {
                position.addToDY(GRAVITY_FAST / TILE_SPRITE_SIZE);
            }

            // Raccoon tail wag / flight effects on Y velocity
            if (runtimeState.getPlayerWagCount() > 0) {
                runtimeState.setPlayerWagCount(runtimeState.getPlayerWagCount() - 1);
                if (hasTail() && position.getDY() > GameConstants.PLAYER_FLY_Y_VELOCITY) {
                    final int flyTime = runtimeState.getPlayerFlyTime();
                    if (flyTime > 0) {
                        if (flyTime >= 15) {
                            position.setDY(GameConstants.PLAYER_FLY_Y_VELOCITY);
                        } else if ((flyTime & 8) != 0) {
                            position.setDY(GameConstants.PLAYER_FLY_APEX_Y_VELOCITY);
                        } else {
                            position.setDY(0);
                        }
                    } else if (position.getDY() >= GameConstants.PLAYER_TAIL_WAG_Y_VELOCITY) {
                        position.setDY(GameConstants.PLAYER_TAIL_WAG_Y_VELOCITY);
                    }
                }
            }

            // Raccoon air drag: when flying or
            // wagging, apply 1 raw unit/frame deceleration toward walk speed.
            // This prevents maintaining launch speed indefinitely during flight.
            if (hasTail() && (runtimeState.getPlayerFlyTime() > 0 || runtimeState.getPlayerWagCount() > 0)) {
                final double dx = position.getDX();
                final double absDx = abs(dx);
                if (absDx > PLAYER_TOP_WALK_SPEED) {
                    if (dx > 0) {
                        position.addToDX(-1.0 / TILE_SPRITE_SIZE);
                    } else {
                        position.addToDX(1.0 / TILE_SPRITE_SIZE);
                    }
                }
            }
        }

        cutJumpShortWhileClinging();

        // Track vertical orientation from the resolved DY for this frame.
        // Mirrors how playerOrientationHorizontal reflects the active movement
        // direction: UP when rising (DY < 0), DOWN when falling (DY > 0),
        // SUSTAINED when grounded. This is read by collision handling on the
        // Y axis in the same way horizontal orientation is read on the X axis.
        if (!runtimeState.isInAir()) {
            orientation.setVertical(SUSTAINED);
        } else if (position.getDY() < 0) {
            orientation.setVertical(UP);
        } else {
            orientation.setVertical(DOWN);
        }
    }
}
