package house.x1337.app.smb3.game.object.level.enemy.koopa.koopaparatroopa;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.base.WalkAnimationClock;
import house.x1337.app.smb3.game.object.level.enemy.koopa.base.KoopaTroopaBody;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopaparatroopa.animator.KoopaParaTroopaAnimator;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.KoopaTroopa;
import house.x1337.app.smb3.game.object.level.water.WaterContact;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.service.LevelObjectData;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Map;
import java.util.OptionalDouble;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.KOOPA_PARATROOPA;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode.GREEN;
import static house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode.RED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.Dimensions.doubleTileHeight;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

@Data
@Prototype
@RequiredArgsConstructor
public final class KoopaParaTroopa implements KoopaTroopaBody {
    private static final int BODY_CANVAS_HEIGHT_PIXELS = 32;
    private static final int BYTE_MASK = 255;
    private static final int FLYING_ANIMATION_RATE = 256;
    private static final int WING_HEIGHT_PIXELS = 16;
    public static final int BACK_COLUMN_OFFSET_PIXELS = 8;
    public static final int CEILING_BOUNCE_Y_VELOCITY_FIXED_POINT = 1;
    public static final int FLIGHT_ACCELERATION_PERIOD_MASK = 3;
    public static final int FLIGHT_HOLD_TICKS = 48;
    public static final int FLYING_WALK_FRAME_SHIFT = 3;
    public static final int HOP_Y_VELOCITY_FIXED_POINT = -48;
    public static final int WALK_FRAME_SHIFT = 2;
    public static final int WING_ABOVE_MIDDLE_ROW_PIXELS = 8;
    public static final int WING_LIFT_FIXED_POINT = 1;
    public static final int WING_PHASE_BIT = 4;
    public static final int WING_PHASE_OFFSET = 3;
    private static final int[] FLIGHT_ACCELERATION = {1, -1};
    private static final int[] FLIGHT_SPEED_LIMIT = {16, -16};
    public static final int[] MIDDLE_ROW_CANVAS_TOP = {11, 9};
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(BOUNDING_BOX_WIDTH, BOUNDING_BOX_HEIGHT);
    private static final Dimensions SPRITE_DIMENSIONS = doubleTileHeight("KoopaParaTroopa");

    private final WaterContact waterContact = new WaterContact();
    @Accessors(fluent = true)
    private final boolean bouncesOffOtherObjects = true;
    private final KoopaParaTroopaAnimator animator = getBean(KoopaParaTroopaAnimator.class);
    private final WalkAnimationClock walkClock = new WalkAnimationClock();
    private final LevelObjectType type = KOOPA_PARATROOPA;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private Geometry wingGeometry;
    private KoopaTroopaMode mode = GREEN;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private boolean ceilingContact;
    private boolean expired;
    private boolean facingRight;
    private boolean groundContact;
    private boolean grounded;
    private boolean handedOver;
    private boolean spawnedIntoScene;
    private boolean wingUp;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int flightDirection;
    private int flightTicks;
    private int flightTimer;
    private int slopeFollowPixels;
    private int walkFrameIndex;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
        updatePose();
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data
            .getEnum(KoopaTroopaMode.class, MODE_ATTRIBUTE)
            .orElse(GREEN);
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
        faceClosestPlayer();

        spriteGeometry = animator.buildSprite(this);
        wingGeometry = animator.buildWingSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        gameEngine.getRootNode().attachChild(wingGeometry);

        positionSprite();
    }

    @Override
    public void detach() {
        KoopaTroopaBody.super.detach();
        wingGeometry = detachPart(wingGeometry);
    }

    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (handedOver) {
            return;
        }
        handedOver = true;
        pendingScoreReward = levelScenePlayer.nextKillChainReward();
        levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        getSoundPlayer().play(ENEMY_STOMP);
        handOverToKoopaTroopa(STOMP_HIT_COOLDOWN_TICKS);
        expired = true;
    }

    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (handedOver) {
            return;
        }
        handedOver = true;
        handOverToKoopaTroopa(NO_HIT_COOLDOWN_TICKS).onTailAttack(levelScenePlayer);
        expired = true;
    }

    @Override
    public void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (handedOver) {
            return;
        }
        handedOver = true;
        handOverToKoopaTroopa(NO_HIT_COOLDOWN_TICKS).onStruckByKickedObject(knockXVelocityFixedPoint);
        expired = true;
    }

    @Override
    public void onStruckByFireball(final int knockXVelocityFixedPoint) {
        if (handedOver) {
            return;
        }
        handedOver = true;
        handOverToKoopaTroopa(NO_HIT_COOLDOWN_TICKS).onStruckByFireball(knockXVelocityFixedPoint);
        expired = true;
    }

    @Override
    public void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public boolean isWinged() {
        return true;
    }

    @Override
    public boolean isHittable() {
        return !handedOver;
    }

    @Override
    public void hurt(final LevelScenePlayer levelScenePlayer) {
        if (!canHurtPlayer()) {
            return;
        }
        levelScenePlayer.getHurtBy(this);
    }

    @Override
    public void onSideCollisionWith(final ActiveLevelObject other) {
        if (mode == RED) {
            return;
        }
        KoopaTroopaBody.super.onSideCollisionWith(other);
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        if (mode == RED) {
            fly();
            return;
        }
        updatePose();

        velocity = velocity.directedX(facingRight, walkSpeedFixedPoint(facingRight));
        stepWalkHorizontally();
        moveVertically();
        applyGravity();
        advanceAnimationClock();

        if (groundContact) {
            velocity = velocity.withY(HOP_Y_VELOCITY_FIXED_POINT);
        } else {
            if (ceilingContact) {
                velocity = velocity.withY(CEILING_BOUNCE_Y_VELOCITY_FIXED_POINT);
            }
            velocity = velocity.plusY(-WING_LIFT_FIXED_POINT);
        }

        if (groundContact && isBlockBumpActiveUnderfoot()) {
            onBumpedFromBelow();
            return;
        }
        positionSprite();
    }

    public WorldOffset wingDrawOffset(final WorldOffset feetAnchor) {
        final float backColumn = facingRight ? 0f : BACK_COLUMN_OFFSET_PIXELS * PIXELS_TO_GAME_UNITS;
        final int wingTopCanvasRow = MIDDLE_ROW_CANVAS_TOP[walkFrameIndex] - WING_ABOVE_MIDDLE_ROW_PIXELS;
        final int wingBottomAboveBodyBottom = BODY_CANVAS_HEIGHT_PIXELS - wingTopCanvasRow - WING_HEIGHT_PIXELS;
        return WorldOffset.of(
            feetAnchor.x() + backColumn,
            spriteDrawOffset(feetAnchor).y() + wingBottomAboveBodyBottom * PIXELS_TO_GAME_UNITS,
            depthInFrontOfBody()
        );
    }

    private void fly() {
        if (flightTimer > 0) {
            flightTimer--;
        }
        updatePose();
        walkClock.advance(FLYING_ANIMATION_RATE);
        position = position.steppedY(velocity);
        if (flightTimer == 0) {
            accelerateFlight();
        }
        positionSprite();
    }

    private void accelerateFlight() {
        flightTicks = (flightTicks + 1) & BYTE_MASK;
        if ((flightTicks & FLIGHT_ACCELERATION_PERIOD_MASK) != 0) {
            return;
        }
        final int direction = flightDirection & 1;
        velocity = velocity.plusY(FLIGHT_ACCELERATION[direction]);
        if (velocity.y() == FLIGHT_SPEED_LIMIT[direction]) {
            flightDirection = (flightDirection + 1) & BYTE_MASK;
            flightTimer = FLIGHT_HOLD_TICKS;
        }
    }

    private void onBumpedFromBelow() {
        handedOver = true;
        final KoopaTroopa troopa = handOverToKoopaTroopa(NO_HIT_COOLDOWN_TICKS);
        troopa.setPendingScoreReward(SCORE_100);
        troopa.onBumpedFromBelow();
        expired = true;
    }

    private boolean isBlockBumpActiveUnderfoot() {
        final int centerColumn = position.plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int feetRow = position.plusY(BODY_SIZE_PIXELS).row();
        return gameEngine.getCollisionGrid().isBlockBumpActiveAt(of(centerColumn, feetRow));
    }

    private KoopaTroopa handOverToKoopaTroopa(final int hitCooldownTicks) {
        final KoopaTroopa troopa = getBean(
            KoopaTroopa.class,
            gameEngine,
            of(position.x() / TILE_SPRITE_SIZE, position.y() / TILE_SPRITE_SIZE)
        );
        troopa.configure(new LevelObjectData(
            Map.of(MODE_ATTRIBUTE, mode.name(), ColorVariant.ATTRIBUTE, colorVariant.number())
        ));
        troopa.replace(this, hitCooldownTicks);
        troopa.setLedgeTurned(flightTicks != 0);
        return troopa;
    }

    private void updatePose() {
        final int walkFrameShift = mode == RED ? FLYING_WALK_FRAME_SHIFT : WALK_FRAME_SHIFT;
        final int frame = (walkClock.getSteps() >> walkFrameShift) & 1;
        if (frame != walkFrameIndex) {
            walkFrameIndex = frame;
            animator.applyCurrentFrame(this);
        }
        wingUp = ((walkClock.getSteps() + WING_PHASE_OFFSET) & WING_PHASE_BIT) == 0;
    }

    private void advanceAnimationClock() {
        walkClock.advance(walkAnimationRate(facingRight));
    }

    @Override
    public void moveVertically() {
        groundContact = false;
        ceilingContact = false;
        final PixelPosition proposed = followSlope(position.steppedY(velocity));
        final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            restOn(landingY.getAsDouble());
            groundContact = true;
            return;
        }
        if (velocity.rising() && isCeilingAbove(proposed)) {
            position = position.withY((double) (proposed.row() + 1) * TILE_SPRITE_SIZE);
            velocity = velocity.withY(0);
            grounded = false;
            ceilingContact = true;
            return;
        }
        position = proposed;
        grounded = false;
    }

    private void positionSprite() {
        final WorldOffset feetAnchor = positionWalkingSprite();
        if (feetAnchor == null) {
            return;
        }
        animator.applyWingFrame(this);
        final WorldOffset wing = wingDrawOffset(feetAnchor);
        placePart(wingGeometry, wing.x(), wing.y(), wing.z());
    }
}
