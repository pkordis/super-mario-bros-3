package house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode;
import house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.base.SlotPredecessor;
import house.x1337.app.smb3.game.object.level.enemy.base.WalkAnimationClock;
import house.x1337.app.smb3.game.object.level.enemy.koopa.base.KoopaTroopaFamilyEnemy;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.animator.KoopaTroopaAnimator;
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
import lombok.experimental.Accessors;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.KOOPA_TROOPA;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode.RED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.HELD;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KICKED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KILLED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.SHELLED;
import static house.x1337.app.smb3.model.game.Dimensions.doubleTileHeight;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

/**
 * The Koopa Troopa: a ground troop that walks (the red one turns back at ledges) and goes into its shell
 * when defeated.
 *
 * <p>This class keeps what is the troopa's own, its lifecycle and walking, and dispatches the tick by state. The
 * shell's behavior and the answers to each kind of contact live on {@code ShellBearingEnemyCapabilities}, and the
 * drawing on {@link KoopaTroopaFamilyEnemy}.
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class KoopaTroopa implements KoopaTroopaFamilyEnemy {
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(BOUNDING_BOX_WIDTH, BOUNDING_BOX_HEIGHT);
    private static final Dimensions SPRITE_DIMENSIONS = doubleTileHeight("KoopaTroopa");
    private static final int LEDGE_RECOVERY_STEPS = 2;

    private final WaterContact waterContact = new WaterContact();
    @Accessors(fluent = true)
    private final boolean bouncesOffOtherObjects = true;
    private final KoopaTroopaAnimator animator = getBean(KoopaTroopaAnimator.class);
    private final WalkAnimationClock walkClock = new WalkAnimationClock();
    private final LevelObjectType type = KOOPA_TROOPA;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private FixedPointVelocity velocity = STILL;
    private Geometry leftShellFootGeometry;
    private Geometry rightShellFootGeometry;
    private Geometry shellGeometry;
    private Geometry spriteGeometry;
    private KoopaTroopaMode mode = RED;
    private ShellBearingEnemyState state = NORMAL;
    private LevelScenePlayer carrier;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private boolean adoptedSlot;
    private boolean expired;
    private boolean facingRight;
    private boolean grounded;
    private boolean ledgeTurned;
    private boolean spawnedIntoScene;
    private boolean upsideDown;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int hitCooldownTicks;
    private int killTally;
    private int slopeFollowPixels;
    private int spinTicks;
    private int wakeUpThrottlePhase;
    private int wakeUpTicks;
    private int walkFrameIndex;

    /**
     * Only the position may be derived here. An enemy is constructed while {@code GameEngine.setupLevel}
     * is still building the collision grid, so there is no scene graph, no players and nothing to ask
     * about the world yet - all of which is why {@link #spawnIntoScene()} exists.
     */
    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data
            .getEnum(KoopaTroopaMode.class, MODE_ATTRIBUTE)
            .orElse(RED);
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
        final Node rootNode = gameEngine.getRootNode();
        spawnedIntoScene = true;
        if (!adoptedSlot) {
            faceClosestPlayer();
        }

        spriteGeometry = animator.buildSprite(this);
        shellGeometry = animator.buildShellSprite(this);
        leftShellFootGeometry = animator.buildShellFootSprite(this, true);
        rightShellFootGeometry = animator.buildShellFootSprite(this, false);
        rootNode.attachChild(spriteGeometry);
        rootNode.attachChild(shellGeometry);
        rootNode.attachChild(leftShellFootGeometry);
        rootNode.attachChild(rightShellFootGeometry);

        showGeometryForState();
        positionSprite();
    }

    @Override
    public void adoptSlotOf(
        final SlotPredecessor predecessor,
        final int hitCooldownTicks
    ) {
        this.position = predecessor.getPosition();
        this.facingRight = predecessor.isFacingRight();
        this.hitCooldownTicks = hitCooldownTicks;
        this.velocity = STILL.directedX(facingRight, WALK_SPEED_FIXED_POINT);
        this.adoptedSlot = true;
    }

    @Override
    public boolean hasAdoptedASlot() {
        return adoptedSlot;
    }

    @Override
    public void detach() {
        KoopaTroopaFamilyEnemy.super.detach();
        shellGeometry = detachPart(shellGeometry);
        leftShellFootGeometry = detachPart(leftShellFootGeometry);
        rightShellFootGeometry = detachPart(rightShellFootGeometry);
    }

    @Override
    public void refreshShellFrame() {
        animator.applyShellFrame(this);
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
            // A kicked shell is knocked back to rest by a bumped block, as a resting one is
            reactToBlockBumpBelow();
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
            // A red Koopa Troopa keeps the same speed on a slope.
            final int walkSpeed = mode == RED ? WALK_SPEED_FIXED_POINT : walkSpeedFixedPoint(facingRight);
            velocity = velocity.directedX(facingRight, walkSpeed);

            stepWalkHorizontally();
            moveVertically();
            advanceWalkFrame();
            if (mode == RED) {
                guardAgainstLedge();
            }
        }
        applyGravity();
        reactToBlockBumpBelow();
        positionSprite();
    }

    public void advanceWalkFrame() {
        // A red Koopa Troopa keeps the same pace on a slope.
        final int rate = mode == RED ? FLAT_WALK_ANIMATION_RATE : walkAnimationRate(facingRight);
        if (!walkClock.advance(rate)) {
            return;
        }
        walkFrameIndex = (walkFrameIndex + 1) % animator.walkFrameCount(this);
        animator.applyCurrentFrame(this);
    }

    private void guardAgainstLedge() {
        if (grounded) {
            ledgeTurned = false;
            return;
        }
        if (ledgeTurned) {
            return;
        }
        ledgeTurned = true;

        facingRight = !facingRight;
        velocity = velocity.negatedX();
        for (int step = 0; step < LEDGE_RECOVERY_STEPS; step++) {
            position = position.steppedX(velocity);
        }
        restOn((double) position.row() * TILE_SPRITE_SIZE);
    }
}
