package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.ThrowingBrotherMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.brother.base.ThrowingBrotherFamilyEnemy;
import house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.animator.BoomerangBrotherAnimator;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion;
import house.x1337.app.smb3.game.object.level.projectile.Boomerang;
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

import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.BOOMERANG_BROTHER;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.ThrowingBrotherMode.GREEN;
import static house.x1337.app.smb3.model.game.Dimensions.doubleTileHeight;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

/**
 * The Boomerang Brother: walks a short patrol right and left with a stop at each end, hops now and then, and throws
 * boomerangs in pairs. See kb/throwing-brothers.md, "The Boomerang Brother".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class BoomerangBrother implements ThrowingBrotherFamilyEnemy {
    public static final int HOP_PERIOD_MASK = 255;
    public static final int HOP_Y_VELOCITY = -48;
    public static final int PATROL_STAGES = 4;
    public static final int STOP_TICKS = 16;
    public static final int THROW_COUNT = 31;
    public static final int THROW_COUNTER_MASK = 191;
    public static final int THROW_COUNTER_WRAP = 255;
    public static final int WALK_COUNTER_STEP = 2;
    public static final int WALK_TICKS = 64;
    private static final Dimensions SPRITE_DIMENSIONS = doubleTileHeight("BoomerangBrother");

    private final BoomerangBrotherAnimator animator = getBean(BoomerangBrotherAnimator.class);
    private final LevelObjectType type = BOOMERANG_BROTHER;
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
    private ThrowingBrotherMode mode = GREEN;
    private boolean expired;
    private boolean facingRight;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int armRaisedTicks;
    private int patrolStage;
    private int patrolTicks;
    private int slopeFollowPixels;
    private int throwCounter;
    private int walkCounter;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
        patrolStage = random.nextInt(PATROL_STAGES);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data
            .getEnum(ThrowingBrotherMode.class, MODE_ATTRIBUTE)
            .orElse(GREEN);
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
        if (armRaisedTicks > 0) {
            armRaisedTicks--;
        }
        if (patrolTicks > 0) {
            patrolTicks--;
        }
        final boolean rising = velocity.rising();
        moveHorizontally();
        moveVertically();
        velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
        if (isOnABumpedBlock(rising)) {
            onBumpedFromBelow();
            positionSprite();
            return;
        }
        final int levelTicks = gameEngine.getLevelFrameCounter().getTicks();
        if ((levelTicks & FACING_PERIOD_MASK) == 0) {
            faceClosestPlayer();
        }
        patrol(levelTicks);
        animator.applyCurrentFrame(this);
        positionSprite();
    }

    /**
     * Stops, walks right, stops, walks left. The speed set here moves him on the next tick. Walking advances the walk
     * frames, may start a hop, and counts towards the next throw.
     */
    @Override
    public void patrol(final int levelTicks) {
        final boolean stopped = (patrolStage & 1) == 0;
        if (stopped) {
            velocity = velocity.withX(0);
            nextStageAfter(WALK_TICKS);
            return;
        }
        velocity = velocity.withX(patrolStage == 1 ? WALK_SPEED_FIXED_POINT : -WALK_SPEED_FIXED_POINT);
        walkCounter += WALK_COUNTER_STEP;
        if ((levelTicks & HOP_PERIOD_MASK) == 0 && random.nextBoolean()) {
            velocity = velocity.withY(HOP_Y_VELOCITY);
        }
        nextStageAfter(STOP_TICKS);
        final int count = throwCounter;
        throwCounter = (throwCounter + 1) & THROW_COUNTER_WRAP;
        if ((count & THROW_COUNTER_MASK) == THROW_COUNT) {
            throwProjectile();
        }
    }

    @Override
    public ThrownProjectile newProjectile() {
        final Boomerang boomerang = getBean(Boomerang.class, gameEngine);
        boomerang.throwFrom(this, isClosestPlayerOnTheRight());
        return boomerang;
    }

    /** Walls stop him, but he does not turn at them: the patrol alone decides his way. */
    @Override
    public void moveHorizontally() {
        final PixelPosition proposed = position.steppedX(velocity);
        if (!isWallAhead(proposed)) {
            position = proposed;
        }
    }

    @Override
    public void moveVertically() {
        final PixelPosition proposed = followSlope(position.steppedY(velocity));
        final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            position = position.withY(landingY.getAsDouble());
            velocity = velocity.withY(0);
            grounded = true;
            return;
        }
        position = proposed;
        grounded = false;
    }

    @Override
    public void advanceWalkFrame(final int rate) {
        // The patrol drives the walk frames.
    }

    private void nextStageAfter(final int nextStageTicks) {
        if (patrolTicks == 0) {
            patrolStage = (patrolStage + 1) % PATROL_STAGES;
            patrolTicks = nextStageTicks;
        }
    }
}
