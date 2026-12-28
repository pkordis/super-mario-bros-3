package house.x1337.app.smb3.game.player.level;

import com.jme3.scene.Node;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PlayerDeathKind;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal;
import house.x1337.app.smb3.enumeration.PlayerVisibility;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.camera.LevelSceneAutoScroll;
import house.x1337.app.smb3.game.camera.LevelSceneHorizontalScroll;
import house.x1337.app.smb3.game.camera.LevelSceneVerticalScroll;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.CarriableLevelObject;
import house.x1337.app.smb3.game.object.level.projectile.PlayerFireballMotionManager;
import house.x1337.app.smb3.game.object.level.reward.FireFlower;
import house.x1337.app.smb3.game.object.level.reward.core.RewardLevelObject;
import house.x1337.app.smb3.game.object.level.reward.SuperLeaf;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.animator.LevelScenePlayerAnimationContext;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.event.PlayerDeathFallEndedEvent;
import house.x1337.app.smb3.model.event.PlayerDeathStartedEvent;
import house.x1337.app.smb3.model.event.StarInvincibilityMusicEndedEvent;
import house.x1337.app.smb3.model.event.StarInvincibilityStartedEvent;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import lombok.Data;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.GameConstants.PLAYER_DEATH_FALL_MAX;
import static house.x1337.app.smb3.GameConstants.PLAYER_DEATH_GRAVITY;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.SUSTAINED;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.enumeration.Reward.ONE_UP;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_UP;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.game.player.factory.PlayerAnimatorFactory.contextForLevel;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_SIZE_TOGGLE;
import static java.lang.Math.clamp;
import static java.lang.Math.min;

/** The player in a level scene: input, physics, collision, transitions and drawing, one tick at a time. */
@Data
@Prototype
public final class LevelScenePlayer implements LevelScenePlayerCapabilities {
    // Raccoon tail-attack hitbox for dynamic objects, in sprite-pixel space: 10 wide, 15 tall, covering
    // the lower body, and placed on the side OPPOSITE the facing the sprite is drawn with -- which is the
    // side the tail is drawn on. The offset follows the drawn facing, so the left-facing art takes +17 and
    // the right-facing art takes -10; see getTailAttackSwingFacing for why that puts the box behind the
    // player on the first strike frame and in front on the second.
    private static final double TAIL_ATTACK_X_OFFSET_FACING_LEFT = 17;
    private static final double TAIL_ATTACK_X_OFFSET_FACING_RIGHT = -10;
    private static final double TAIL_ATTACK_WIDTH = 10;
    private static final double TAIL_ATTACK_Y_OFFSET = 16;
    private static final double TAIL_ATTACK_HEIGHT = 15;
    private static final int TAIL_ATTACK_STRIKE_FRAME_EARLY = 12;
    private static final int TAIL_ATTACK_STRIKE_FRAME_LATE = 9;

    // The swing mirrors the sprite partway through: the tail animation flips it horizontally on the frame
    // the counter reads 11 and flips it back on 3, so the counter range (11, 3] is drawn -- and struck --
    // facing the other way.
    private static final int TAIL_ATTACK_FLIP_FROM_FRAME = 11;
    private static final int TAIL_ATTACK_FLIP_UNTIL_FRAME = 3;

    // Tail attack against static blocks is NOT the box above: it probes a single point and looks up the
    // one tile containing it (Y = 28, X = -6 or +21). Keyed off the drawn facing like the object box, so
    // it too sits behind the drawn facing. It also fires on one frame only, 9 -- not on 12 like the
    // object test.
    private static final double TAIL_ATTACK_BLOCK_PROBE_X_FACING_LEFT = 21;
    private static final double TAIL_ATTACK_BLOCK_PROBE_X_FACING_RIGHT = -6;
    private static final double TAIL_ATTACK_BLOCK_PROBE_Y = 28;

    private final PlayerRuntimeState runtimeState = getBean(PlayerRuntimeState.class);
    private final LevelScenePlayerAnimationContext animationContext;
    private final PlayerInputHandler inputHandler;
    private final PlayerPosition position;
    private final PlayerOrientation orientation;
    private final PlayerData playerData;
    private final GameEngine gameEngine;

    private PlayerVisibility visibility = FOREGROUND;
    private LevelSceneVerticalScroll verticalScroll;
    private LevelSceneAutoScroll autoScroll;
    private PlayerMode mode;
    private Node node;

    /**
     * Guards the one-shot {@link PlayerDeathFallEndedEvent} publish at the end of the death throe, so the body's fall
     * is reported exactly once even though {@link #tickDeath()} keeps running until the engine swaps the scene out.
     */
    private boolean deathEventPublished;

    /**
     * The state behind {@link LevelScenePlayerPipeUsingCapabilities#isPipeTransitPublished()}: guards the one-shot
     * transit request when the pipe countdown runs out, as {@link #deathEventPublished} guards the death's.
     */
    private boolean pipeTransitPublished;

    /** The state behind {@link LevelScenePlayerWarpCapabilities#isWarpTransitPublished()}, as for the pipe's. */
    private boolean warpTransitPublished;

    /** While set, the player is drawn but not updated at all; see kb/toad-house.md, "Toad's message". */
    private boolean frozen;

    public LevelScenePlayer(
        final GameEngine gameEngine,
        final PlayerData playerData
    ) {
        this.gameEngine = gameEngine;
        this.playerData = playerData;
        this.inputHandler = getBean(
            PlayerInputHandler.class,
            gameEngine
        );
        this.position = initializePosition();
        this.verticalScroll = getBean(LevelSceneVerticalScroll.class, getLevelScene());
        this.autoScroll = createAutoScroll();
        this.animationContext = contextForLevel(this);
        this.orientation = new PlayerOrientation(RIGHT, SUSTAINED);
    }

    /**
     * The player's box against active objects this tick, in level pixels: the small box when small or ducking.
     * See kb/code-notes/LevelScenePlayer.md, "getObjectCollisionBounds".
     */
    public AxisAlignedBoundingBox getObjectCollisionBounds() {
        final boolean largeStanding = isLarge() && !runtimeState.isDucking();
        // Edges from the (left, width, top, height) offsets: large standing spans X [+3, +13] / Y [+5, +30],
        // small or ducking spans X [+4, +12] / Y [+17, +30].
        final double left = position.getX() + (largeStanding ? 3 : 4);
        final double right = position.getX() + (largeStanding ? 13 : 12);
        final double top = position.getY() + (largeStanding ? 5 : 17);
        final double bottom = position.getY() + 30;
        return new AxisAlignedBoundingBox(left, top, right, bottom);
    }

    /** Whether the carry button is held this tick. Read held, never as a press: the press belongs to the tail swing. */
    public boolean isCarryButtonHeld() {
        return inputHandler.isActive(HANDLER_RUN);
    }

    @Override
    public LevelScenePlayer asLevelScenePlayer() {
        return this;
    }

    /** Whether the tail swing is on one of the two frames that hit objects. */
    public boolean isTailAttackStriking() {
        if (!hasTail()) {
            return false;
        }
        final int countdown = runtimeState.getPlayerTailAttackCountdown();
        return countdown == TAIL_ATTACK_STRIKE_FRAME_EARLY || countdown == TAIL_ATTACK_STRIKE_FRAME_LATE;
    }

    /**
     * The facing the tail swing is drawn and struck with this tick, mirrored mid-swing. See
     * kb/code-notes/LevelScenePlayer.md, "getTailAttackSwingFacing".
     */
    public PlayerOrientationHorizontal getTailAttackSwingFacing() {
        final int countdown = runtimeState.getPlayerTailAttackCountdown();
        final boolean flipped = countdown <= TAIL_ATTACK_FLIP_FROM_FRAME
            && countdown > TAIL_ATTACK_FLIP_UNTIL_FRAME;
        return orientation.getHorizontal().oppositeIf(flipped);
    }

    /**
     * The tail's box against objects this tick, behind the drawn facing. Only meaningful while
     * {@link #isTailAttackStriking()}.
     */
    public AxisAlignedBoundingBox getTailAttackBounds() {
        final double left = position.getX() + (getTailAttackSwingFacing() == RIGHT
            ? TAIL_ATTACK_X_OFFSET_FACING_RIGHT
            : TAIL_ATTACK_X_OFFSET_FACING_LEFT);
        final double top = position.getY() + TAIL_ATTACK_Y_OFFSET;
        return new AxisAlignedBoundingBox(left, top, left + TAIL_ATTACK_WIDTH, top + TAIL_ATTACK_HEIGHT);
    }

    /** Whether the tail swing is on the single frame that strikes blocks. */
    public boolean isTailAttackStrikingBlocks() {
        return hasTail() && runtimeState.getPlayerTailAttackCountdown() == TAIL_ATTACK_STRIKE_FRAME_LATE;
    }

    public double getTailAttackBlockProbeX() {
        return position.getX() + (getTailAttackSwingFacing() == RIGHT
            ? TAIL_ATTACK_BLOCK_PROBE_X_FACING_RIGHT
            : TAIL_ATTACK_BLOCK_PROBE_X_FACING_LEFT);
    }

    /**
     * Blocks are struck at a single probe point, not with the object box, so a swing never reaches the row above.
     * See kb/code-notes/LevelScenePlayer.md, "getTailAttackBlockProbeY".
     */
    public double getTailAttackBlockProbeY() {
        return position.getY() + TAIL_ATTACK_BLOCK_PROBE_Y;
    }

    /** Strikes the block under the tail's probe point. Objects are struck later, in the object pass. */
    private void resolveTailAttackAgainstBlocks() {
        if (isTailAttackStrikingBlocks()) {
            getCollisionGrid().resolveTailAttack(this, getTailAttackBlockProbeX(), getTailAttackBlockProbeY());
        }
    }

    @Override
    public void setMode(final PlayerMode playerMode) {
        this.mode = playerMode;
        if (node != null) {
            rebuildGeometry(node);
            updateVisualPosition();
        }
    }

    @Override
    public void updateInCameraState(final CameraState cameraState) {
        // X follows the player node inside the level's scroll window. Y is driven by the vertical-scroll
        // model instead of the node so the camera stays locked at the bottom of
        // a horizontal level (World 1-1) rather
        // than scrolling on every jump. A scene that scrolls by itself drives X from its auto-scroll, and Y too when
        // it follows a camera timeline.
        // Called once, at spawn.
        cameraState.setTarget(node);
        cameraState.setHorizontalScroll(new LevelSceneHorizontalScroll());
        if (autoScroll != null) {
            cameraState.setHorizontalScrollProvider(autoScroll::getInterpolatedCameraX);
            cameraState.setVerticalScrollProvider(
                autoScroll.drivesTheVerticalAxis()
                    ? autoScroll::getInterpolatedCameraY
                    : verticalScroll::getInterpolatedCameraY
            );
        } else {
            cameraState.setHorizontalScrollProvider(null);
            cameraState.setVerticalScrollProvider(verticalScroll::getInterpolatedCameraY);
        }
    }

    private LevelSceneAutoScroll createAutoScroll() {
        final ScrollMode scrollMode = getLevelScene().getScrollMode();
        if (scrollMode == null || !scrollMode.isAutomatic()) {
            return null;
        }
        return getBean(LevelSceneAutoScroll.class, getLevelScene(), gameEngine.getCameraState(), verticalScroll);
    }

    /** A walk started next shows the walk's first picture. */
    public void startWalkCycle() {
        animationContext.startWalkCycle();
    }

    @Override
    public void advanceAnimation() {
        animationContext.update(this);
        applyStarPalette();
        // Paired with the frame the animator just chose, because the hurt-flash blanking is part of drawing
        // that frame rather than a separate effect: it is decided before any sprite is drawn.
        applyHurtFlashVisibility();
    }

    @Override
    public void updateFrame() {
        // The swing counter first, and outside every early return below: it is a shared counter that
        // advances on the unconditional path after the player update, so it ticks through a halt, through
        // a suit loss and through the death throe alike. See tickTailAttackCountdown for what gating it
        // strands.
        tickTailAttackCountdown();

        // The carry lag flag, for the same reason and in the same place: a lag flag that stops being
        // advanced is a lag flag that lies, and this one gates every pickup.
        advanceCarryLag();

        // A throw is asked for only on a tick that reaches the throw check below
        runtimeState.setFireballThrowRequested(false);

        // The vertical scroll, for the same reason: every tick starts from a camera at rest, and only a tick that
        // reaches updateVerticalScroll below moves it. A tick that returns early would otherwise leave the previous
        // tick's camera move in place, and the render frames between ticks would keep easing across it, so the view
        // would flicker for the whole pause wherever the screen refreshes faster than the simulation.
        verticalScroll.hold();
        if (autoScroll != null) {
            autoScroll.hold();
        }

        // Nothing of the player runs while the scene fades in: it is not drawn, and it starts once the scene shows
        if (gameEngine.isLevelSceneFadingIn()) {
            position.snapshotPrevious();
            return;
        }

        // The death throe owns the tick: it freezes gameplay and plays out its own rise-and-fall off
        // the bottom of the screen (the death routine owns the Y motion while the rest of the game is
        // halted). Checked first: a dying player runs no physics, input or transition.
        if (runtimeState.isDying()) {
            tickDeath();
            return;
        }

        // The small→Super grow transition owns the tick: advance only the grow
        // flicker and skip all physics/input.
        if (runtimeState.isTransitioning()) {
            tickModeTransition();
            return;
        }

        // Going into a pipe owns the tick and drops the rest of the player update: no input, physics,
        // collision, scrolling or pit check, so a pipe on the bottom row never counts as falling off the level.
        if (runtimeState.isEnteringPipe()) {
            tickPipeEntering();
            return;
        }

        // So does going through a door, until the trip puts the player in the other one
        if (runtimeState.isEnteringDoor()) {
            tickDoorEntering();
            return;
        }

        // Coming out of a pipe owns the tick in the same way
        if (runtimeState.isExitingPipe()) {
            tickPipeExiting();
            return;
        }

        // The warp note block's trip owns the tick as well, going up and coming out alike, without halting gameplay
        if (runtimeState.isWarpAscending()) {
            tickWarpAscent();
            return;
        }
        if (runtimeState.isWarpArriving()) {
            tickWarpArrival();
            return;
        }

        // Another player is mid-transition and has halted gameplay: freeze this player in place. Snapshot
        // so render interpolation holds steady rather than easing toward a stale target.
        if (gameEngine.isGameplayHalted()) {
            position.snapshotPrevious();
            return;
        }

        // Frozen by the scene: only drawn, in the pose, place and speed it was frozen with
        if (frozen) {
            position.snapshotPrevious();
            return;
        }

        // The run-off has ended where the player stands
        if (isRunOffHalted()) {
            position.snapshotPrevious();
            return;
        }

        // Past the level's right edge in the end-level run-off there is nothing to stand on, so the player walks on at
        // the height it left at, with no gravity, collision or pit check.
        if (isRunningOff() && isPastTheLevelsRightEdge()) {
            tickBeyondTheLevel();
            return;
        }

        final StaticEnvironmentCollisionGrid collisionGrid = gameEngine.getCollisionGrid();

        // Capture the pre-tick position for render interpolation. Done here
        // (rather than in the engine loop) so the engine never dereferences a
        // player's position — MapPlayer, which has none, simply no-ops.
        position.snapshotPrevious();

        handleSizeToggle();

        // Ducking is handled early so the flag is current for the height offset and collision probes.
        handleDucking(inputHandler);

        // Determine collision height offset from the ducking flag (Y=20 when small or ducking, Y=10
        // otherwise).
        final int heightOffset = determineHeightOffset();

        // Emergency exit (emexit) detection — checks for a solid non-one-way tile
        // above the player's head at horizontal center (X+8).
        final boolean lowClearance = isLowClearance(collisionGrid, heightOffset);
        if (lowClearance) {
            position.setDX(0);
            position.incrementX();
            runtimeState.setLowClearanceGrace(4);
        } else if (runtimeState.getLowClearanceGrace() > 0) {
            runtimeState.setLowClearanceGrace(runtimeState.getLowClearanceGrace() - 1);
        }

        // In or out of water from where the player is before moving; at the surface this holds back the rise
        tickSplashDisabledCountdown();
        updateWaterState(collisionGrid, inputHandler, heightOffset);

        // Advance position. A slope pulls a moving player downhill on top of their own speed, for the step only.
        final double slopePull = position.getDX() == 0 ? 0 : runtimeState.getSlopePull() / (double) TILE_SPRITE_SIZE;
        position.addToX(clamp(position.getDX() + slopePull, -4, 4));
        if (runtimeState.isInAir()) {
            position.addToY(min(4, position.getDY()));
        }

        // In low clearance new presses are dropped; held directions still steer the facing and animation.
        if (lowClearance) {
            inputHandler.consumePress(HANDLER_JUMP);
            inputHandler.consumePress(HANDLER_RUN);
        }
        if (runtimeState.isInWater()) {
            handleUnderwaterHorizontalMovement(inputHandler);
            handlePowerMeterAndRunFlag(inputHandler);
            handleSwimVerticalMovement(inputHandler);
        } else {
            runtimeState.setSwimStroked(false);
            handleHorizontalMovement(inputHandler);
            handlePowerMeterAndRunFlag(inputHandler);
            handleVerticalMovement(inputHandler);
        }
        handleFlyTimeCountdown();

        // The run-off owns the facing and the walk, whatever the friction above made of DX
        if (isRunningOff()) {
            applyRunOffWalk();
        }
        if (runtimeState.isHeldStill()) {
            position.setDX(0);
        }

        // In low clearance only the 1 px slide moves the player, so no velocity may carry over.
        if (lowClearance) {
            position.setDX(0);
        }

        // Collision detection — suppress horizontal wall correction during
        // low clearance and for a few frames after exiting. On exit, the
        // horizontal probes may detect the ceiling block edge as a wall
        // and snap the player backward, causing a visible camera jolt.
        final boolean suppressWalls = lowClearance || runtimeState.getLowClearanceGrace() > 0;
        final int viewX = confineToTheView();
        final boolean hitSomething = collisionGrid.handleCollision(this, suppressWalls);

        // Only a side of the view moving in, against terrain holding the player back, can put the player outside the
        // view: squeezed to death, whatever the suit
        if (isOutsideTheViewSides()) {
            die();
            advanceAnimation();
            updateVisualPosition();
            return;
        }

        // The slide drives the horizontal velocity from the ground the collision pass just stood the player on
        handleSliding(inputHandler, hitSomething);

        // Refine the logical state after physics + collision
        refinePlayerState(inputHandler, hitSomething, lowClearance);
        if (runtimeState.isInWater()) {
            applyWaterRestrictions();
            breatheOut(inputHandler);
        }
        position.setSlopeDrawOffset(collisionGrid.findSlopeDrawOffset(this));

        // A scene that scrolls by itself moves its view on only on the ticks that run the player's physics, once the
        // player has moved
        advanceAutoScroll(viewX);

        if (hasTail()) {
            // Tail attack (raccoon/tanooki B press on ground). Big and small
            // Mario are tailless, so they never trigger it.
            handleTailAttack(inputHandler);

            // Resolve the swing against terrain in the same breath as advancing it, now that
            // collision has settled this tick's position. Objects are struck later, from the
            // broadphase pass, keeping the player and object passes separate.
            resolveTailAttackAgainstBlocks();
        }
        if (mode.throwsFireballs()) {
            // The fireballs' manager throws it once every object has moved this tick
            if (inputHandler.consumePress(HANDLER_RUN)) {
                runtimeState.setFireballThrowRequested(true);
                getBean(PlayerFireballMotionManager.class).requestThrow(this);
            }
        }

        // Special tiles such as pipes are handled after solid-tile and tail-block collision.
        // Going into a pipe ends the tick there: the player is drawn and the rest of the update is skipped.
        if (enterPipeIfPossible() || enterDoorIfPossible()) {
            return;
        }

        tickStarInvincibilityCountdown();

        // Advance raccoon sprite animation (walk cycle, still/moving transitions)
        advanceAnimation();

        // Only now, on a frame the player was actually drawn as itself, does the hurt flash advance.
        // Both early returns above are frames that never reach it — the poof owns the drawing for its
        // whole duration — which is precisely what holds the invincibility at full length until gameplay
        // resumes. Decremented after advanceAnimation so this frame's visibility came from the
        // pre-decrement value.
        runtimeState.decrementHurtInvincibility();

        // The turn-around face timer, decremented right after the test that chose the face-forward frame
        // so, like the flash above, after advanceAnimation, because this tick's pose belonged to the
        // pre-decrement value.
        runtimeState.decrementTurnAroundFace();

        // The kick pose timer, decremented in that same block right after the frame was chosen and so for
        // the same reason.
        tickKickPose();
        runtimeState.decrementFireballThrow();

        // Advance the vertical camera scroll (locked at the level bottom unless
        // flying/climbing).
        updateVerticalScroll();

        // Sync visual
        updateVisualPosition();

        // Fall in a pit and die
        if (hasFallenOutOfTheView()) {
            dieByFallingOff();
            applyHurtFlashVisibility();
        }
    }

    private void handleSizeToggle() {
        if (inputHandler.consumePress(HANDLER_SIZE_TOGGLE)) {
            if (getMode() == SHRUNK) {
                setMode(NORMAL);
            } else if (getMode() == NORMAL) {
                setMode(FIRE);
            } else if (getMode() == FIRE) {
                setMode(RACCOON);
            } else {
                setMode(SHRUNK);
            }
        }
    }

    private void tickDeath() {
        position.snapshotPrevious();

        // A pit death has no throe: nothing moves and nothing is drawn while the death music plays. The
        // level's end comes from PlayerDeathSequence when the music finishes, not from here.
        if (runtimeState.isDyingByFallingOff()) {
            applyHurtFlashVisibility();
            return;
        }

        // Pre-launch pause (a 48-tick countdown): the dead sprite is drawn in place with
        // no motion while the countdown runs; the rise-and-fall begins only once it reaches zero. This
        // is the beat where the body hangs in contact with the enemy that killed it before popping up.
        if (runtimeState.isDeathPausing()) {
            runtimeState.decrementDeathPause();
            advanceAnimation();
            updateVisualPosition();
            return;
        }

        applyDeathGravityStep(position);
        advanceAnimation();
        updateVisualPosition();

        if (!deathEventPublished && hasFallenOffLevel(position, getLevelScene().getDimensions().rows())) {
            deathEventPublished = true;
            gameEngine.publish(new PlayerDeathFallEndedEvent());
        }
    }

    void applyDeathGravityStep(final PlayerPosition position) {
        position.addToDY(PLAYER_DEATH_GRAVITY);
        if (position.getDY() > PLAYER_DEATH_FALL_MAX) {
            position.setDY(PLAYER_DEATH_FALL_MAX);
        }
        position.addToY(position.getDY());
    }

    boolean hasFallenOffLevel(final PlayerPosition position, final int rows) {
        return position.getY() > (double) (rows + 1) * TILE_SPRITE_SIZE;
    }

    @Override
    public boolean isHaltingGameplay() {
        return runtimeState.isTransitioning() || runtimeState.isDying() || runtimeState.isInPipe();
    }

    @Override
    public void announceDeath(final PlayerDeathKind kind) {
        // A death closes the P-Switch window at once, quietly: the death music is about to silence the level anyway
        gameEngine.getCollisionGrid().getPowerSwitchTimeWindow().reset();
        gameEngine.publish(new PlayerDeathStartedEvent(kind));
        endStarInvincibility();
    }

    public boolean isStarInvincible() {
        return runtimeState.isStarInvincible();
    }

    /** Starts the star invincibility over, and the star music with it, whether or not it was already running. */
    public void startStarInvincibility() {
        runtimeState.startStarInvincibility();
        gameEngine.publish(new StarInvincibilityStartedEvent());
    }

    public void endStarInvincibility() {
        if (runtimeState.isStarInvincible()) {
            runtimeState.endStarInvincibility();
            gameEngine.publish(new StarInvincibilityMusicEndedEvent());
        }
    }

    @Override
    public void onRewardConsumption(final RewardLevelObject reward) {
        final PlayerMode mode = getMode();
        final boolean extraLife = reward.getRewardType() == ONE_UP;
        if (runtimeState.isTransitioning() || runtimeState.isInPipe() || runtimeState.isWarping()) {
            getSoundPlayer().play(extraLife ? SoundEffect.ONE_UP : POWER_UP);
            return;
        }
        if (extraLife) {
            getSoundPlayer().play(SoundEffect.ONE_UP);
        } else if (mode == SHRUNK) {
            turnToNormal();
            getSoundPlayer().play(POWER_UP);
        } else if (reward instanceof FireFlower && mode != FIRE) {
            turnToFire();
            getSoundPlayer().play(POWER_UP);
        } else if (reward instanceof SuperLeaf && mode != RACCOON) {
            turnToRaccoon();
            getSoundPlayer().play(TANOOKI);
        } else {
            getSoundPlayer().play(POWER_UP);
        }
    }

    @Override
    public void onTransitionComplete(final PlayerMode newPlayerMode) {
        setMode(newPlayerMode);
    }

    @Override
    public void interpolateVisualPosition(final double alpha) {
        if (getNode() == null || getLevelScene() == null) {
            return;
        }
        // Linearly interpolate between previous and current simulation positions
        final PlayerPosition interpolated = position.interpolateBetweenPreviousAndCurrent(alpha);
        final PlayerPosition interpolatedPosition = interpolated
            .toTileUnitBased(getLevelScene().getDimensions());

        placeNode(interpolatedPosition);

        // The carried object is placed off the same interpolated position, or it would lag its holder and shake.
        placeCarriedObject(interpolated);

        // Advance the camera's vertical scroll with the same alpha so the Y axis
        // interpolates in lockstep with the node (X follows the node, inside the scroll window).
        verticalScroll.interpolate(alpha);
        if (autoScroll != null) {
            autoScroll.interpolate(alpha);
        }
    }

    private void placeCarriedObject(final PlayerPosition at) {
        final CarriableLevelObject carried = runtimeState.getCarriedObject();
        if (carried == null) {
            return;
        }
        carried.drawCarriedAt(carried.carryAnchorFrom(this, at.getX(), at.getY()));
    }

    @Override
    public void onLayerSwitch() {
        setVisibility(getVisibility().opposite());
        updateForegroundLayerBuckets();
    }

    public boolean isCompact() {
        return isSmall() || getRuntimeState().isDucking();
    }
}
