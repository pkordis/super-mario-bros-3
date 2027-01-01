package house.x1337.app.smb3.game.object.level.enemy.brother.hammer;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.HammerBrotherMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.brother.base.ThrowingBrotherFamilyEnemy;
import house.x1337.app.smb3.game.object.level.enemy.brother.hammer.animator.HammerBrotherAnimator;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion;
import house.x1337.app.smb3.game.object.level.projectile.Hammer;
import house.x1337.app.smb3.game.object.level.projectile.ThrownProjectile;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.service.LevelObjectData;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.OptionalDouble;
import java.util.Random;
import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.HAMMER_BROTHER;
import static house.x1337.app.smb3.enumeration.LevelType.HAMMER_BRO;
import static house.x1337.app.smb3.enumeration.enemy.HammerBrotherMode.NORMAL;
import static house.x1337.app.smb3.model.game.Dimensions.doubleTileHeight;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Math.floor;
import static java.lang.Math.floorMod;

/**
 * The Hammer Brother: paces back and forth, faces the player all the time, jumps up through the platform above or
 * down through the one under him, and throws hammers in arcs. See kb/throwing-brothers.md, "The Hammer Brother".
 *
 * <p>The choice of jump compares the figure's top, measured as in a level {@value #REFERENCE_LEVEL_ROWS} rows tall,
 * with {@value #SMALL_JUMP_ONLY_BELOW} and {@value #HIGH_JUMP_ONLY_FROM} within each {@value #JUMP_BAND_PIXELS} px
 * band.
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class HammerBrother implements ThrowingBrotherFamilyEnemy {
    public static final int AIR_THROW_MASK = 63;
    public static final int GROUND_THROW_MASK = 31;
    public static final int HIGH_JUMP_ONLY_FROM = 128;
    public static final int HIGH_JUMP_PASS_THROUGH_TICKS = 32;
    public static final int HIGH_JUMP_Y_VELOCITY = -96;
    public static final int JUMP_BAND_PIXELS = 256;
    public static final int JUMP_WAIT_RANDOM_STEPS = 32;
    public static final int JUMP_WAIT_TICKS = 192;
    public static final int REFERENCE_LEVEL_ROWS = 27;
    public static final int SMALL_JUMP_ONLY_BELOW = 48;
    public static final int SMALL_JUMP_PASS_THROUGH_TICKS = 40;
    public static final int SMALL_JUMP_Y_VELOCITY = -48;
    public static final int THROW_COUNT = 31;
    public static final int THROW_COUNTER_IDLE_MASK = 7;
    public static final int THROW_COUNTER_VALUES = 256;
    public static final int WALK_DIRECTION_BIT = 64;
    public static final int WALK_SPEED = 6;
    private static final Dimensions SPRITE_DIMENSIONS = doubleTileHeight("HammerBrother");

    private final HammerBrotherAnimator animator = getBean(HammerBrotherAnimator.class);
    private final LevelObjectType type = HAMMER_BROTHER;
    private final HammerBrotherMode mode = NORMAL;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private EnemyKnockMotion knockMotion;
    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private PixelPosition position;
    private RandomGenerator random = new Random();
    private Reward pendingScoreReward;
    private boolean expired;
    private boolean facingRight;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private boolean touchingGround;
    private double groundY;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int armRaisedTicks;
    private int jumpWaitTicks;
    private int passThroughTicks;
    private int slopeFollowPixels;
    private int throwCounter;
    private int walkCounter;
    private int walkPhase;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
        if (isInABattle()) {
            throwCounter = random.nextInt(THROW_COUNTER_VALUES);
        }
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
    }

    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        faceClosestPlayer();
        spriteGeometry = animator.buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        positionSprite();
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        if (knockMotion != null) {
            tickKnockedOut();
            return;
        }
        countDownTimers();
        faceClosestPlayer();
        final int levelTicks = gameEngine.getLevelFrameCounter().getTicks();
        walk();
        final boolean rising = velocity.rising();
        moveHorizontally();
        moveVertically();
        velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
        if (isOnABumpedBlock(rising)) {
            onBumpedFromBelow();
            positionSprite();
            return;
        }
        patrol(levelTicks);
        animator.applyCurrentFrame(this);
        positionSprite();
    }

    /** Counts towards the next throw, faster on the ground than in the air, and throws on the count. */
    @Override
    public void patrol(final int levelTicks) {
        if ((levelTicks & THROW_COUNTER_IDLE_MASK) != 0) {
            throwCounter = (throwCounter + 1) % THROW_COUNTER_VALUES;
        }
        final int mask = touchingGround ? GROUND_THROW_MASK : AIR_THROW_MASK;
        if ((throwCounter & mask) == THROW_COUNT && armRaisedTicks == 0) {
            throwProjectile();
        }
    }

    @Override
    public ThrownProjectile newProjectile() {
        final Hammer hammer = getBean(Hammer.class, gameEngine);
        hammer.throwFrom(this, isClosestPlayerOnTheRight());
        return hammer;
    }

    @Override
    public boolean isTooFarOffScreenToThrow() {
        return isHorizontallyOffScreen();
    }

    /** Walls stop him, but he does not turn at them: his pacing alone decides his way. */
    @Override
    public void moveHorizontally() {
        final PixelPosition proposed = position.steppedX(velocity);
        if (!isWallAhead(proposed)) {
            position = proposed;
        }
    }

    /** Moves through anything; a floor he reaches is only noted, and he settles on it on his next tick. */
    @Override
    public void moveVertically() {
        position = followSlope(position.steppedY(velocity));
        final OptionalDouble landingY = velocity.rising() ? OptionalDouble.empty() : findLandingY(position);
        touchingGround = landingY.isPresent();
        if (touchingGround) {
            groundY = landingY.getAsDouble();
        }
    }

    @Override
    public void advanceWalkFrame(final int rate) {
        // His own pacing drives the walk frames.
    }

    private void countDownTimers() {
        if (armRaisedTicks > 0) {
            armRaisedTicks--;
        }
        if (jumpWaitTicks > 0) {
            jumpWaitTicks--;
        }
        if (passThroughTicks > 0) {
            passThroughTicks--;
        }
    }

    /**
     * Paces at a fixed speed, in the air too. On a floor he settles on it once a jump's pass-through is over, steps
     * his legs, and jumps when the wait between jumps is out.
     */
    private void walk() {
        walkPhase++;
        velocity = velocity.withX((walkPhase & WALK_DIRECTION_BIT) != 0 ? WALK_SPEED : -WALK_SPEED);
        grounded = false;
        if (!touchingGround) {
            walkCounter = 0;
            return;
        }
        if (passThroughTicks > 0) {
            return;
        }
        position = position.withY(groundY);
        velocity = velocity.withY(0);
        grounded = true;
        walkCounter++;
        if (jumpWaitTicks == 0) {
            jump();
        }
    }

    private void jump() {
        jumpWaitTicks = JUMP_WAIT_TICKS + random.nextInt(JUMP_WAIT_RANDOM_STEPS) * 2;
        final boolean high = isHighJumpNext();
        velocity = velocity.withY(high ? HIGH_JUMP_Y_VELOCITY : SMALL_JUMP_Y_VELOCITY);
        passThroughTicks = high ? HIGH_JUMP_PASS_THROUGH_TICKS : SMALL_JUMP_PASS_THROUGH_TICKS;
    }

    /** Low in his band he always jumps high, near its top always small, and anywhere between either way. */
    private boolean isHighJumpNext() {
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        final int referenceShift = (REFERENCE_LEVEL_ROWS - rows) * TILE_SPRITE_SIZE;
        final int heightInBand = floorMod((int) floor(figureTopLeft().y()) + referenceShift, JUMP_BAND_PIXELS);
        if (heightInBand >= HIGH_JUMP_ONLY_FROM) {
            return true;
        }
        return heightInBand >= SMALL_JUMP_ONLY_BELOW && random.nextBoolean();
    }

    private boolean isInABattle() {
        final LevelScene levelScene = gameEngine.getLevelScene();
        return levelScene != null && levelScene.getType() == HAMMER_BRO;
    }
}
