package house.x1337.app.smb3.game.object.level.enemy.drybones;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.DryBonesMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.base.GroundWalkingEnemy;
import house.x1337.app.smb3.game.object.level.enemy.drybones.animator.DryBonesAnimator;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion;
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

import java.util.OptionalDouble;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.DRY_BONES;
import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;
import static house.x1337.app.smb3.enumeration.enemy.DryBonesMode.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.shellKill;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

/**
 * Dry Bones walks like the green Koopa Troopa, turning at walls and walking off ledges. Stomped, it falls apart into a
 * harmless heap of bones for a while, then pulls itself together and walks on towards the player. Fire, the tail and
 * blocks bumped from below do nothing to it; a star or a shell knocks it out for good. See kb/fortress.md,
 * "Dry Bones".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class DryBones implements GroundWalkingEnemy {
    public static final int CEILING_BOUNCE_Y_VELOCITY = 8;
    public static final int WALK_FRAME_BIT = 8;
    public static final int[] COLLAPSE_STAGE_TICKS = {16, 10, 6, 6, 6, 6, 255, 10};
    public static final int[] HEAD_RAISE_BY_STAGE = {0, 0, 0, 1, 2, 1, 0, 0, 0};
    public static final int FIRST_COLLAPSE_STAGE = COLLAPSE_STAGE_TICKS.length;
    public static final int STANDING_STAGE = 1;
    public static final int CRUMBLING_STAGE_RISING = 2;
    private static final int BOUNDING_BOX_LEFT_OFFSET = 1;
    private static final int BOUNDING_BOX_TOP_OFFSET = 2;
    private static final int PICTURE_LEFT_OF_BODY_PIXELS = 8;
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(13, 8);
    private static final Dimensions SPRITE_DIMENSIONS = new Dimensions(
        "DryBones",
        2 * TILE_SIZE_GAME_UNITS,
        2 * TILE_SIZE_GAME_UNITS
    );

    private final DryBonesAnimator animator = getBean(DryBonesAnimator.class);
    private final LevelObjectType type = DRY_BONES;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private DryBonesMode mode = NORMAL;
    private EnemyKnockMotion knockMotion;
    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private boolean expired;
    private boolean facingRight;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int collapseStage;
    private int collapseTicks;
    private int slopeFollowPixels;
    private int walkFrame;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data.getEnum(DryBonesMode.class, MODE_ATTRIBUTE).orElse(NORMAL);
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
            knockMotion.advance();
            position = position.stepped(knockMotion.getStepVelocity());
            animator.applyCurrentFrame(this);
            positionSprite();
            return;
        }
        if (isCollapsed()) {
            tickTheCollapse();
        } else {
            velocity = velocity.directedX(facingRight, WALK_SPEED_FIXED_POINT);
        }
        moveHorizontally();
        moveVertically();
        velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
        if (grounded) {
            walkFrame = (gameEngine.getLevelFrameCounter().getTicks() & WALK_FRAME_BIT) == 0 ? 0 : 1;
        }
        animator.applyCurrentFrame(this);
        positionSprite();
    }

    /** Counts down the stage it is in; the last one ends with it walking off towards the player. */
    private void tickTheCollapse() {
        collapseTicks--;
        if (collapseTicks > 0) {
            return;
        }
        collapseStage--;
        if (collapseStage == 0) {
            faceClosestPlayer();
            return;
        }
        collapseTicks = COLLAPSE_STAGE_TICKS[collapseStage - 1];
    }

    public boolean isCollapsed() {
        return collapseStage > 0;
    }

    /** @return whether it shows the heap of bones it lies in, rather than falling apart or pulling together */
    public boolean isLyingInAHeap() {
        return collapseStage > CRUMBLING_STAGE_RISING && collapseStage < FIRST_COLLAPSE_STAGE;
    }

    /** @return whether it shows itself falling apart, or pulling itself back together */
    public boolean isCrumbling() {
        return collapseStage == FIRST_COLLAPSE_STAGE || collapseStage == CRUMBLING_STAGE_RISING;
    }

    /** @return how many pixels the skull is lifted off the heap, the warning that it is about to get up */
    public int headRaisePixels() {
        return HEAD_RAISE_BY_STAGE[collapseStage];
    }

    /** @return which walk picture it shows: they change every eight ticks, and only on the ground */
    public int walkFrameIndex() {
        return collapseStage == STANDING_STAGE ? 1 : walkFrame;
    }

    @Override
    public void advanceWalkFrame(final int rate) {
        // The level's tick count drives the walk frames.
    }

    @Override
    public void moveHorizontally() {
        final PixelPosition proposed = position.steppedX(velocity);
        if (isWallAhead(proposed)) {
            if (!isCollapsed()) {
                facingRight = !facingRight;
            }
            return;
        }
        position = proposed;
    }

    @Override
    public void moveVertically() {
        final PixelPosition proposed = followSlope(position.steppedY(velocity));
        if (velocity.rising() && isCeilingAbove(proposed)) {
            velocity = velocity.withY(CEILING_BOUNCE_Y_VELOCITY);
            return;
        }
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

    public void faceClosestPlayer() {
        final double center = position.x() + BODY_SIZE_PIXELS / 2.0;
        facingRight = getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(player -> player.getPosition().getX() + BODY_SIZE_PIXELS / 2.0 >= center)
            .orElse(facingRight);
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            position.plus(BOUNDING_BOX_LEFT_OFFSET, BOUNDING_BOX_TOP_OFFSET),
            BOUNDS_PIXELS
        );
    }

    @Override
    public boolean isHittable() {
        return knockMotion == null;
    }

    @Override
    public boolean canHurtPlayer() {
        return isHittable() && !isCollapsed();
    }

    @Override
    public boolean isDefeated() {
        return knockMotion != null;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean bouncesOffOtherObjects() {
        return !isCollapsed();
    }

    @Override
    public void onSideCollisionWith(final ActiveLevelObject other) {
        if (isCollapsed()) {
            return;
        }
        final AxisAlignedBoundingBox otherBounds = other.getBounds();
        final double otherCenterX = (otherBounds.left() + otherBounds.right()) / 2.0;
        facingRight = otherCenterX < position.x() + BODY_SIZE_PIXELS / 2.0;
    }

    @Override
    public void hurt(final LevelScenePlayer levelScenePlayer) {
        if (canHurtPlayer()) {
            levelScenePlayer.getHurtBy(this);
        }
    }

    /** A stomp makes it fall apart; one on a heap of bones does nothing. */
    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (!isHittable() || isCollapsed()) {
            return;
        }
        collapseStage = FIRST_COLLAPSE_STAGE;
        collapseTicks = COLLAPSE_STAGE_TICKS[collapseStage - 1];
        velocity = velocity.withX(0);
        pendingScoreReward = levelScenePlayer.nextKillChainReward();
        levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        getSoundPlayer().play(BREAKING_BLOCK);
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
    public void onSlidInto(final LevelScenePlayer levelScenePlayer) {
        onPlayerOverlap(levelScenePlayer);
    }

    @Override
    public void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (isHittable()) {
            knockMotion = shellKill(knockXVelocityFixedPoint);
        }
    }

    /**
     * Draws the picture over the body, its head reaching out ahead of it, mirrored when it faces right (the art faces
     * left). The picture is twice the body's width and centred on it, so mirroring keeps the body in place.
     */
    private void positionSprite() {
        final WorldOffset feetAnchor = pixelToWorldOffset(position);
        if (feetAnchor == null) {
            return;
        }
        final float width = SPRITE_DIMENSIONS.width();
        spriteGeometry.setLocalScale(facingRight ? -1f : 1f, 1f, 1f);
        feetAnchor
            .plus((facingRight ? width : 0f) - PICTURE_LEFT_OF_BODY_PIXELS * PIXELS_TO_GAME_UNITS, 0f, 0f)
            .applyTo(spriteGeometry, getScreenPixelGrid());
    }
}
