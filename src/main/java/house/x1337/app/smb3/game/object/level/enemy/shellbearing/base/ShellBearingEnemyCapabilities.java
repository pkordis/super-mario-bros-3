package house.x1337.app.smb3.game.object.level.enemy.shellbearing.base;

import house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.CarriableLevelObject;
import house.x1337.app.smb3.game.object.level.KillTallyAware;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import java.util.OptionalDouble;

import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.HELD;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KICKED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KILLED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.SHELLED;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.BUMP_LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.Direction.LEFT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.Direction.RIGHT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.KNOCK_X_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Integer.signum;
import static java.lang.Math.round;

/**
 * Everything a shell-bearing enemy does with its shell: going into it and waking out of it, resting and bouncing,
 * being picked up, carried and kicked, rolling, the kills it deals and takes on the way, and how it answers the
 * players' stomps, tail and blocks bumped from below.
 */
public interface ShellBearingEnemyCapabilities extends ShellBearingEnemyBody, CarriableLevelObject, KillTallyAware {
    int CEILING_BOUNCE_Y_VELOCITY_FIXED_POINT = 16;
    int CRUSH_LAUNCH_Y_VELOCITY_FIXED_POINT = -64;
    int SHELL_CHAIN_KNOCK_X_VELOCITY_FIXED_POINT = 16;
    int SHELL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT = EnemyKnockMotion.SHELL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT;
    int SHELL_LANDING_X_DAMPING = 2;
    int SHELL_LANDING_Y_DAMPING = 4;
    int SHELL_MIN_BOUNCE_Y_VELOCITY_FIXED_POINT = -2;
    int SHELL_ROLL_RE_DROP_Y_VELOCITY_FIXED_POINT = 13;
    int SHELL_ROLL_X_VELOCITY_FIXED_POINT = 24;
    int SHELL_SHAKE_THRESHOLD_TICKS = 96;
    int SHELL_SPIN_BEATS = 4;
    int SHELL_SPIN_TICKS_PER_BEAT = 2;
    int TAIL_STRIKE_HIT_COOLDOWN_TICKS = 12;
    int WAKE_UP_THROTTLE_MASK_HELD = 3;
    int WAKE_UP_THROTTLE_MASK_SHELLED = 1;
    int WAKE_UP_TICKS = 255;
    double WHAM_TAIL_OFFSET_PIXELS = 16;

    ShellBearingEnemyState getState();
    boolean isUpsideDown();
    int getHitCooldownTicks();
    int getSpinTicks();
    int getWakeUpThrottlePhase();
    int getWakeUpTicks();
    void positionSprite();
    void refreshShellFrame();
    void setCarrier(LevelScenePlayer carrier);
    void setHitCooldownTicks(int hitCooldownTicks);
    void setKillTally(int killTally);
    void setLedgeTurned(boolean ledgeTurned);
    void setSpinTicks(int spinTicks);
    void setState(ShellBearingEnemyState state);
    void setUpsideDown(boolean upsideDown);
    void setWakeUpThrottlePhase(int wakeUpThrottlePhase);
    void setWakeUpTicks(int wakeUpTicks);
    void showGeometryForState();

    @Override
    default void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (getHitCooldownTicks() == 0 && getState() == SHELLED) {
            getShellStompedBy(levelScenePlayer);
            return;
        }
        if (getHitCooldownTicks() == 0 && getState() == KICKED) {
            setHitCooldownTicks(STOMP_HIT_COOLDOWN_TICKS);
            levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
            getSoundPlayer().play(ENEMY_STOMP);
            setVelocity(STILL);
            enterShell();
            return;
        }
        if (!canHurtPlayer()) {
            return;
        }
        setHitCooldownTicks(STOMP_HIT_COOLDOWN_TICKS);
        setPendingScoreReward(levelScenePlayer.nextKillChainReward());
        levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        getSoundPlayer().play(ENEMY_STOMP);
        enterShell();
    }

    private void getShellStompedBy(final LevelScenePlayer levelScenePlayer) {
        setPendingScoreReward(levelScenePlayer.nextKillChainReward());
        levelScenePlayer.kickWithoutPose(this);
    }

    @Override
    default void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        final boolean playerOnTheLeft = isPlayerOnTheLeft(levelScenePlayer);

        setHitCooldownTicks(TAIL_STRIKE_HIT_COOLDOWN_TICKS);
        launchAwayFromPlayer(LAUNCH_Y_VELOCITY_FIXED_POINT, playerOnTheLeft);
        setUpsideDown(true);
        enterShell();
        spawnTailFlash(levelScenePlayer, playerOnTheLeft);
        getSoundPlayer().play(KOOPA_SHELL);
    }

    @Override
    default void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        holdKickOrHurt(levelScenePlayer);
    }

    @Override
    default void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        holdKickOrHurt(levelScenePlayer);
    }

    @Override
    default boolean canHurtPlayer() {
        return (getState() == NORMAL || getState() == KICKED) && getHitCooldownTicks() == 0;
    }

    @Override
    default boolean isHittable() {
        return getState() != KILLED;
    }

    @Override
    default boolean isDefeated() {
        return getState() == KILLED;
    }

    @Override
    default void hurt(final LevelScenePlayer levelScenePlayer) {
        if (!canHurtPlayer()) {
            return;
        }
        if (getState() == KICKED && isPlayerChasingThisShell(levelScenePlayer)) {
            return;
        }
        levelScenePlayer.getHurtBy(this);
    }

    @Override
    default void moveVertically() {
        final PixelPosition proposed = followSlope(getPosition().steppedY(getVelocity()));
        final OptionalDouble landingY = getVelocity().descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            restOn(landingY.getAsDouble());
            return;
        }
        setPosition(proposed);
        setGrounded(false);
    }

    default void reactToBlockBumpBelow() {
        if (!isGrounded()) {
            return;
        }
        final int centerColumn = getPosition().plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int feetRow = getPosition().plusY(BODY_SIZE_PIXELS).row();
        if (!getCollisionGrid().isBlockBumpActiveAt(of(centerColumn, feetRow))) {
            return;
        }
        onBumpedFromBelow();
    }

    default void onBumpedFromBelow() {
        launchAwayFromPlayer(BUMP_LAUNCH_Y_VELOCITY_FIXED_POINT, isClosestPlayerOnTheLeft());
        setUpsideDown(true);
        setFacingRight(false);
        enterShell();
        getSoundPlayer().play(KOOPA_SHELL);
    }

    default void launchAwayFromPlayer(
        final int launchYVelocityFixedPoint,
        final boolean playerOnTheLeft
    ) {
        final EnemyKnockMotion.Direction knockDirection = playerOnTheLeft ? LEFT : RIGHT;
        setVelocity(new FixedPointVelocity(
            knockDirection.getValue() * KNOCK_X_VELOCITY_FIXED_POINT,
            launchYVelocityFixedPoint
        ));
        setGrounded(false);
    }

    default boolean isPlayerOnTheLeft(final LevelScenePlayer levelScenePlayer) {
        final double playerX = levelScenePlayer.getPosition().getX();
        return playerX + BODY_SIZE_PIXELS / 2.0 < getPosition().x() + BODY_SIZE_PIXELS / 2.0;
    }

    default void spawnTailFlash(
        final LevelScenePlayer levelScenePlayer,
        final boolean playerOnTheLeft
    ) {
        final double tailSideOffset = playerOnTheLeft ? WHAM_TAIL_OFFSET_PIXELS : -WHAM_TAIL_OFFSET_PIXELS;
        getBean(TailAttackFlashMotionManager.class).spawn(
            getGameEngine(),
            of(
                levelScenePlayer.getPosition().getX() + tailSideOffset,
                levelScenePlayer.getPosition().getY() + WHAM_TAIL_OFFSET_PIXELS
            )
        );
    }

    default void enterShell() {
        endCarry();
        setState(SHELLED);
        setWakeUpTicks(WAKE_UP_TICKS);
        setWakeUpThrottlePhase(0);
        setLedgeTurned(false);
        setKillTally(0);
        setSpinTicks(0);
        showGeometryForState();
        refreshShellFrame();
        positionSprite();
    }

    default void wakeUp() {
        endCarry();
        setState(NORMAL);
        setUpsideDown(false);
        faceClosestPlayer();
        showGeometryForState();
        positionSprite();
    }

    default void runWakeUpClock() {
        final ShellBearingEnemyState state = getState();
        if ((state != SHELLED && state != HELD) || getWakeUpTicks() == 0) {
            return;
        }
        setWakeUpThrottlePhase((getWakeUpThrottlePhase() + 1) & WAKE_UP_THROTTLE_MASK_HELD);
        final int throttleMask = state == HELD
            ? WAKE_UP_THROTTLE_MASK_HELD
            : WAKE_UP_THROTTLE_MASK_SHELLED;
        if (getWakeUpTicks() >= SHELL_SHAKE_THRESHOLD_TICKS && (getWakeUpThrottlePhase() & throttleMask) != 0) {
            return;
        }
        setWakeUpTicks(getWakeUpTicks() - 1);
    }

    default void moveShellHorizontally() {
        final FixedPointVelocity velocity = getVelocity();
        if (velocity.stationaryX()) {
            return;
        }
        final PixelPosition proposed = getPosition().steppedX(stepThroughWater(velocity));
        if (isWallAhead(proposed)) {
            setFacingRight(!isFacingRight());
            setVelocity(velocity.negatedX());
            return;
        }
        setPosition(proposed);
    }

    default void moveShellVertically() {
        final FixedPointVelocity velocity = getVelocity();
        final PixelPosition proposed = followSlope(getPosition().steppedY(velocity));
        final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            final int impactYVelocityFixedPoint = velocity.y();
            restOn(landingY.getAsDouble());
            dampenLanding(impactYVelocityFixedPoint);
            return;
        }
        if (velocity.rising() && isCeilingAbove(proposed)) {
            final int headRow = proposed.row();
            setPosition(getPosition().withY((double) (headRow + 1) * TILE_SPRITE_SIZE));
            setVelocity(velocity.withY(CEILING_BOUNCE_Y_VELOCITY_FIXED_POINT));
            setGrounded(false);
            return;
        }
        setPosition(proposed);
        setGrounded(false);
    }

    private void dampenLanding(final int impactYVelocityFixedPoint) {
        setVelocity(getVelocity().withX(getVelocity().x() / SHELL_LANDING_X_DAMPING));
        final int reboundYVelocity = -(impactYVelocityFixedPoint / SHELL_LANDING_Y_DAMPING);
        if (reboundYVelocity < SHELL_MIN_BOUNCE_Y_VELOCITY_FIXED_POINT) {
            setVelocity(getVelocity().withY(reboundYVelocity));
            setGrounded(false);
        }
    }

    default void holdKickOrHurt(final LevelScenePlayer levelScenePlayer) {
        if (!isCarriable()) {
            hurt(levelScenePlayer);
            return;
        }
        if (!levelScenePlayer.canPickUpCarriable()) {
            return;
        }
        if (!levelScenePlayer.isCarryButtonHeld()) {
            levelScenePlayer.kickOnContact(this);
            return;
        }
        levelScenePlayer.pickUp(this);
    }

    @Override
    default boolean isCarriable() {
        return getState() == SHELLED && getHitCooldownTicks() == 0;
    }

    @Override
    default boolean isCarried() {
        return getState() == HELD;
    }

    @Override
    default boolean isCarriedHazard() {
        return getState() == HELD && getHitCooldownTicks() == 0;
    }

    @Override
    default void onCarried(final LevelScenePlayer levelScenePlayer) {
        setCarrier(levelScenePlayer);
        setState(HELD);
        setVelocity(STILL);
        setGrounded(false);
        showGeometryForState();
        setPosition(carryAnchorFor(levelScenePlayer));
        positionSprite();
    }

    default void tickHeld() {
        runWakeUpClock();
        if (getWakeUpTicks() == 0) {
            breakFreeOfTheHands();
            return;
        }
        final LevelScenePlayer carrier = getCarrier();
        if (carrier == null) {
            // Defensive only: nothing clears the carrier without leaving this state. Falling back to a
            // resting shell keeps the object reachable rather than stranding it mid-carry.
            endCarry();
            setState(SHELLED);
            setVelocity(STILL);
            setGrounded(false);
            showGeometryForState();
            positionSprite();
            return;
        }
        if (!carrier.isCarryButtonHeld()) {
            carrier.releaseCarriedObject();
            return;
        }
        setPosition(carryAnchorFor(carrier));
        detectWater();
    }

    default void endCarry() {
        final LevelScenePlayer holder = getCarrier();
        setCarrier(null);
        if (holder == null || holder.getRuntimeState().getCarriedObject() != this) {
            return;
        }
        // The turn-around pose is deliberately left running. Its countdown and draw depend on the pose
        // timer alone, not on whether the player is still holding something, so a player who lets go two
        // ticks into the pose keeps facing the camera for the remaining five.
        holder.getRuntimeState().setCarriedObject(null);
    }

    @Override
    default void onKilledByCarryContact(final LevelScenePlayer carrier) {
        final int inheritedXVelocity = carrier == null ? 0 : playerXVelocityFixedPoint(carrier);
        setPendingScoreReward(SCORE_100);
        onStruckByKickedObject(inheritedXVelocity);
        getSoundPlayer().play(KOOPA_SHELL);
    }

    private void breakFreeOfTheHands() {
        if (isPressedIntoTheWorld()) {
            endCarry();
            crushUpward();
            return;
        }
        // wakeUp() ends the carry itself, as every exit from the held state does.
        wakeUp();
    }

    private boolean isPressedIntoTheWorld() {
        final PixelPosition position = getPosition();
        final StaticEnvironmentCollisionGrid collisionGrid = getCollisionGrid();
        final int centerColumn = position.plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int midRow = position.plusY(BODY_SIZE_PIXELS / 2.0).row();
        return collisionGrid.isWallOrCeilingSolidTile(of(position.column(), midRow))
            || collisionGrid.isWallOrCeilingSolidTile(
                of(position.plusX(BODY_SIZE_PIXELS - 1).column(), midRow)
            )
            || collisionGrid.isWallOrCeilingSolidTile(of(centerColumn, position.row()))
            || collisionGrid.isGroundSolidTile(
                of(centerColumn, position.plusY(BODY_SIZE_PIXELS).row())
            );
    }

    @Override
    default void onKicked(
        final LevelScenePlayer levelScenePlayer,
        final boolean toTheRight
    ) {
        final boolean outOfTheHands = getState() == HELD;
        setHitCooldownTicks(KICK_HIT_COOLDOWN_TICKS);
        setKillTally(0);
        setSpinTicks(0);
        endCarry();

        if (outOfTheHands && isWallBesideKick(toTheRight)) {
            crushUpward();
            return;
        }

        setVelocity(new FixedPointVelocity(kickXVelocity(levelScenePlayer, toTheRight), 0));
        setState(KICKED);
        setGrounded(false);
        showGeometryForState();
        refreshShellFrame();
        positionSprite();
        getSoundPlayer().play(KOOPA_SHELL);
    }

    @Override
    default boolean isKickedHazard() {
        return getState() == KICKED;
    }

    default boolean isRolling() {
        return getState() == KICKED;
    }

    default int getSpinBeat() {
        return getSpinTicks() / SHELL_SPIN_TICKS_PER_BEAT % SHELL_SPIN_BEATS;
    }

    default boolean isPlayerChasingThisShell(final LevelScenePlayer levelScenePlayer) {
        final int playerXVelocity = playerXVelocityFixedPoint(levelScenePlayer);
        if (playerXVelocity == 0 || signum(playerXVelocity) != signum(getVelocity().x())) {
            return false;
        }
        final boolean shellIsToTheRight = getPosition().x() > levelScenePlayer.getPosition().getX();
        return shellIsToTheRight == (playerXVelocity > 0);
    }

    default void tickKicked() {
        moveKickedHorizontally();
        final boolean landed = moveKickedVertically();
        applyGravity();
        if (landed) {
            setVelocity(getVelocity().withY(SHELL_ROLL_RE_DROP_Y_VELOCITY_FIXED_POINT));
        }
        advanceSpinFrame();
        positionSprite();
    }

    default int rollLaunchXVelocity() {
        return isClosestPlayerOnTheLeft()
            ? -SHELL_ROLL_X_VELOCITY_FIXED_POINT
            : SHELL_ROLL_X_VELOCITY_FIXED_POINT;
    }

    private void moveKickedHorizontally() {
        final FixedPointVelocity velocity = getVelocity();
        if (velocity.stationaryX()) {
            return;
        }
        final PixelPosition proposed = getPosition().steppedX(stepThroughWater(velocity));
        if (isWallAhead(proposed)) {
            bumpOffBlocks(proposed);
            // Turning about: the facing and the velocity both reverse.
            setFacingRight(!isFacingRight());
            setVelocity(velocity.negatedX());
            return;
        }
        setPosition(proposed);
    }

    private boolean moveKickedVertically() {
        final PixelPosition proposed = followSlope(getPosition().steppedY(getVelocity()));
        final OptionalDouble landingY = getVelocity().descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isEmpty()) {
            setPosition(proposed);
            setGrounded(false);
            return false;
        }
        if (getVelocity().stationaryX()) {
            setVelocity(getVelocity().withX(rollLaunchXVelocity()));
        }
        setPosition(getPosition().withY(landingY.getAsDouble()));
        setGrounded(true);
        return true;
    }

    private void bumpOffBlocks(final PixelPosition proposed) {
        final PixelPosition position = getPosition();
        final double probeX = getVelocity().movingRight()
            ? proposed.x() + BODY_SIZE_PIXELS - 1
            : proposed.x();
        final double probeY = position.y() + BODY_SIZE_PIXELS / 2.0;
        final StaticEnvironmentCollisionGrid collisionGrid = getCollisionGrid();
        getSoundPlayer().play(BLOCK);
        collisionGrid
            .findClosestPlayerTo(position.x(), position.y())
            .ifPresent(player -> collisionGrid.resolveKickedObjectStrike(player, probeX, probeY));
    }

    private void advanceSpinFrame() {
        final int previousBeat = getSpinBeat();
        setSpinTicks(getSpinTicks() + 1);
        if (getSpinBeat() != previousBeat) {
            refreshShellFrame();
        }
    }

    private boolean isWallBesideKick(final boolean toTheRight) {
        setVelocity(getVelocity().withX(toTheRight
            ? KICK_WALL_PROBE_X_VELOCITY_FIXED_POINT
            : -KICK_WALL_PROBE_X_VELOCITY_FIXED_POINT));
        return isWallAhead(getPosition());
    }

    private int kickXVelocity(
        final LevelScenePlayer levelScenePlayer,
        final boolean toTheRight
    ) {
        final int base = toTheRight ? KICK_X_VELOCITY_FIXED_POINT : -KICK_X_VELOCITY_FIXED_POINT;
        final int playerXVelocity = playerXVelocityFixedPoint(levelScenePlayer);
        if (signum(base) != signum(playerXVelocity)) {
            return base;
        }
        return base + (playerXVelocity >> 1);
    }

    @Override
    default void onKickedInto(final ActiveLevelObject other) {
        if (getState() != KICKED) {
            return;
        }
        // A zero X velocity counts as not moving left, so a shell that has just landed and not yet
        // re-launched knocks rightward.
        final int knockAway = getVelocity().movingLeft()
            ? -SHELL_CHAIN_KNOCK_X_VELOCITY_FIXED_POINT
            : SHELL_CHAIN_KNOCK_X_VELOCITY_FIXED_POINT;
        final boolean mutualKick = other.isKickedHazard();
        final int knockBack = other.getVelocity().movingLeft()
            ? SHELL_CHAIN_KNOCK_X_VELOCITY_FIXED_POINT
            : -SHELL_CHAIN_KNOCK_X_VELOCITY_FIXED_POINT;

        other.onStruckByKickedObject(knockAway);
        getSoundPlayer().play(KOOPA_SHELL);
        if (mutualKick) {
            onStruckByKickedObject(knockBack);
            return;
        }
        setPendingScoreReward(resolveKillReward());
        setKillTally(nextKillTally());
    }

    @Override
    default void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (getState() == KILLED) {
            return;
        }
        if (getState() == KICKED) {
            setPendingScoreReward(resolveKillReward());
        }
        dieFlipped(new FixedPointVelocity(knockXVelocityFixedPoint, SHELL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT));
    }

    @Override
    default void knockOutByFireball(final int knockXVelocityFixedPoint) {
        if (getState() != KILLED) {
            dieFlipped(new FixedPointVelocity(knockXVelocityFixedPoint, FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT));
        }
    }

    /** Killed upside down and thrown with {@code launchVelocity}, falling out of the level from there. */
    default void dieFlipped(final FixedPointVelocity launchVelocity) {
        endCarry();
        setState(KILLED);
        setUpsideDown(true);
        setKillTally(0);
        setVelocity(launchVelocity);
        setGrounded(false);
        showGeometryForState();
        positionSprite();
    }

    default void tickKilled() {
        setPosition(getPosition().stepped(stepThroughWater(getVelocity())));
        applyGravity();
        positionSprite();
    }

    /**
     * Killed on the spot for 100 points and thrown straight up - a shell kicked into a wall it is already
     * touching, or one that wakes up inside the terrain while held.
     */
    private void crushUpward() {
        setPendingScoreReward(SCORE_100);
        setState(KILLED);
        setUpsideDown(true);
        setVelocity(new FixedPointVelocity(0, CRUSH_LAUNCH_Y_VELOCITY_FIXED_POINT));
        setGrounded(false);
        showGeometryForState();
        positionSprite();
        getSoundPlayer().play(KOOPA_SHELL);
    }

    private int playerXVelocityFixedPoint(final LevelScenePlayer levelScenePlayer) {
        return (int) round(levelScenePlayer.getPosition().getDX() * TILE_SPRITE_SIZE);
    }
}
