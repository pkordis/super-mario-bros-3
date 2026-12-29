package house.x1337.app.smb3.game.object.level.enemy.buzzybeetle;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.BuzzyBeetleMode;
import house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.base.WalkAnimationClock;
import house.x1337.app.smb3.game.object.level.enemy.buzzybeetle.animator.BuzzyBeetleAnimator;
import house.x1337.app.smb3.game.object.level.enemy.shellbearing.base.ShellBearingEnemy;
import house.x1337.app.smb3.game.object.level.water.WaterContact;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.service.LevelObjectData;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.BUZZY_BEETLE;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.HELD;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KICKED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KILLED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.SHELLED;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.BUMP_LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.Dimensions.fullTile;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

/**
 * The Buzzy Beetle: a one-tile shell-bearing enemy that fire cannot hurt. On the ground it acts as the green Koopa
 * Troopa does. Placed right under a solid tile it walks upside down on that ceiling, and lets go as a kicked shell when
 * the player passes within {@value #CEILING_DROP_RANGE_PIXELS} pixels of it horizontally. See kb/dynamic-entities.md,
 * "Buzzy Beetle".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class BuzzyBeetle implements ShellBearingEnemy {
    public static final int CEILING_DROP_RANGE_PIXELS = 48;
    public static final int CEILING_HOLD_Y_VELOCITY_FIXED_POINT = -1;
    public static final int CEILING_MISSES_TO_DROP = 2;
    public static final int CEILING_WALK_FRAME_BIT = 8;
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(BOUNDING_BOX_WIDTH, BOUNDING_BOX_HEIGHT);
    private static final Dimensions SPRITE_DIMENSIONS = fullTile("BuzzyBeetle");

    private final WaterContact waterContact = new WaterContact();
    private final BuzzyBeetleAnimator animator = getBean(BuzzyBeetleAnimator.class);
    private final WalkAnimationClock walkClock = new WalkAnimationClock();
    private final LevelObjectType type = BUZZY_BEETLE;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private BuzzyBeetleMode mode = BuzzyBeetleMode.NORMAL;
    private FixedPointVelocity velocity = STILL;
    private Geometry shellGeometry;
    private Geometry spriteGeometry;
    private LevelScenePlayer carrier;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private ShellBearingEnemyState state = NORMAL;
    private boolean ceilingWalking;
    private boolean expired;
    private boolean facingRight;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private boolean upsideDown;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int ceilingMissedTicks;
    private int hitCooldownTicks;
    private int killTally;
    private int slopeFollowPixels;
    private int spinTicks;
    private int wakeUpThrottlePhase;
    private int wakeUpTicks;
    private int walkFrameIndex;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data
            .getEnum(BuzzyBeetleMode.class, MODE_ATTRIBUTE)
            .orElse(BuzzyBeetleMode.NORMAL);
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            position.plus(BOUNDING_BOX_LEFT_OFFSET, BOUNDING_BOX_TOP_OFFSET),
            BOUNDS_PIXELS
        );
    }

    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        takeUpPlacement();

        final Node rootNode = gameEngine.getRootNode();
        spriteGeometry = animator.buildSprite(this);
        shellGeometry = animator.buildShellSprite(this);
        rootNode.attachChild(spriteGeometry);
        rootNode.attachChild(shellGeometry);

        showGeometryForState();
        positionSprite();
    }

    /**
     * Faces the closest player and, when a solid tile sits right above it, takes hold of that ceiling: upside down
     * and a pixel up into it, where its head touches the tile it hangs from.
     */
    public void takeUpPlacement() {
        faceClosestPlayer();
        final Coordinates cellAbove = of(position.plusX(BODY_SIZE_PIXELS / 2.0).column(), position.plusY(-1).row());
        if (!getCollisionGrid().isWallOrCeilingSolidTile(cellAbove)) {
            return;
        }
        ceilingWalking = true;
        upsideDown = true;
        position = position.plusY(-1);
        velocity = STILL.withY(CEILING_HOLD_Y_VELOCITY_FIXED_POINT);
    }

    /** A Buzzy Beetle that leaves its walk, for its shell or its death, never walks on the ceiling again. */
    public void setState(final ShellBearingEnemyState state) {
        this.state = state;
        if (state != NORMAL) {
            ceilingWalking = false;
        }
    }

    @Override
    public boolean isWalkingUpsideDown() {
        return ceilingWalking;
    }

    @Override
    public boolean bouncesOffOtherObjects() {
        return !ceilingWalking;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public int getShellDropPixels() {
        return upsideDown ? 0 : 1;
    }

    @Override
    public void setLedgeTurned(final boolean ledgeTurned) {
        // It never turns back at a ledge.
    }

    @Override
    public void detach() {
        ShellBearingEnemy.super.detach();
        shellGeometry = detachPart(shellGeometry);
    }

    @Override
    public void refreshShellFrame() {
        animator.applyShellFrame(this);
    }

    /** Knocked off a ceiling by the tail it dies at once, rather than going into its shell. */
    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (!ceilingWalking) {
            ShellBearingEnemy.super.onTailAttack(levelScenePlayer);
            return;
        }
        final boolean playerOnTheLeft = isPlayerOnTheLeft(levelScenePlayer);
        hitCooldownTicks = TAIL_STRIKE_HIT_COOLDOWN_TICKS;
        pendingScoreReward = SCORE_100;
        launchAwayFromPlayer(LAUNCH_Y_VELOCITY_FIXED_POINT, playerOnTheLeft);
        dieFlipped(velocity);
        spawnTailFlash(levelScenePlayer, playerOnTheLeft);
        getSoundPlayer().play(KOOPA_SHELL);
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        if (hitCooldownTicks > 0) {
            hitCooldownTicks--;
        }
        if (state == HELD) {
            tickHeld();
            return;
        }
        if (state == KILLED) {
            tickKilled();
            return;
        }
        if (state == KICKED) {
            tickKicked();
            reactToBlockBumpBelow();
            return;
        }
        if (ceilingWalking) {
            tickOnTheCeiling();
            return;
        }

        runWakeUpClock();

        if (state == SHELLED) {
            if (wakeUpTicks == 0) {
                wakeUp();
                return;
            }
            moveShellHorizontally();
            moveShellVertically();
        } else {
            velocity = velocity.directedX(facingRight, walkSpeedFixedPoint(facingRight));
            stepWalkHorizontally();
            moveVertically();
            advanceWalkFrame();
        }
        applyGravity();
        reactToBlockBumpBelow();
        positionSprite();
    }

    public void advanceWalkFrame() {
        if (!walkClock.advance(walkAnimationRate(facingRight))) {
            return;
        }
        walkFrameIndex = (walkFrameIndex + 1) % animator.walkFrameCount(this);
        animator.applyCurrentFrame(this);
    }

    /**
     * One tick upside down: a bumped block knocks it off, a wall turns it, the ceiling's end turns it back once and
     * drops it if there is no ceiling the other way either, and a player passing below drops it.
     */
    private void tickOnTheCeiling() {
        if (getCollisionGrid().isBlockBumpActiveAt(ceilingCell())) {
            knockOffTheCeiling();
            return;
        }
        walkFrameIndex = (gameEngine.getLevelFrameCounter().getTicks() & CEILING_WALK_FRAME_BIT) == 0 ? 0 : 1;
        animator.applyCurrentFrame(this);

        velocity = velocity.directedX(facingRight, WALK_SPEED_FIXED_POINT).withY(CEILING_HOLD_Y_VELOCITY_FIXED_POINT);
        final PixelPosition proposed = position.steppedX(velocity);
        final boolean wallAhead = isWallAhead(proposed);
        if (!wallAhead) {
            position = proposed;
        }
        if (getCollisionGrid().isWallOrCeilingSolidTile(ceilingCell())) {
            ceilingMissedTicks = 0;
        } else {
            ceilingMissedTicks++;
            if (ceilingMissedTicks >= CEILING_MISSES_TO_DROP) {
                dropOffTheCeiling();
                return;
            }
            facingRight = !facingRight;
            velocity = velocity.negatedX();
            position = position.steppedX(velocity);
        }
        if (isClosestPlayerWithinDropRange()) {
            dropOffTheCeiling();
            return;
        }
        if (wallAhead) {
            facingRight = !facingRight;
        }
        positionSprite();
    }

    private Coordinates ceilingCell() {
        return of(position.plusX(BODY_SIZE_PIXELS / 2.0).column(), position.row());
    }

    private boolean isClosestPlayerWithinDropRange() {
        return getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(player -> player.getPosition().getX() - position.x())
            .filter(distance -> distance >= -CEILING_DROP_RANGE_PIXELS && distance < CEILING_DROP_RANGE_PIXELS)
            .isPresent();
    }

    /** Lets go as a kicked shell, still upside down and with no speed across: it rolls once it lands. */
    private void dropOffTheCeiling() {
        velocity = velocity.withX(0);
        killTally = 0;
        spinTicks = 0;
        grounded = false;
        setState(KICKED);
        showGeometryForState();
        refreshShellFrame();
        positionSprite();
    }

    private void knockOffTheCeiling() {
        pendingScoreReward = SCORE_100;
        launchAwayFromPlayer(BUMP_LAUNCH_Y_VELOCITY_FIXED_POINT, isClosestPlayerOnTheLeft());
        dieFlipped(velocity);
        getSoundPlayer().play(KOOPA_SHELL);
    }
}
