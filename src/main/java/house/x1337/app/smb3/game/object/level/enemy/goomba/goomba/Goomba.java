package house.x1337.app.smb3.game.object.level.enemy.goomba.goomba;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.GoombaMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.base.SlotPredecessor;
import house.x1337.app.smb3.game.object.level.enemy.base.SlotSuccessor;
import house.x1337.app.smb3.game.object.level.enemy.base.WalkAnimationClock;
import house.x1337.app.smb3.game.object.level.enemy.goomba.base.GoombaFamilyEnemy;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.animator.GoombaAnimator;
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

import static com.jme3.renderer.queue.RenderQueue.Bucket.Translucent;
import static com.jme3.renderer.queue.RenderQueue.Bucket.Transparent;
import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY_IN_PIPE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.GoombaMode.NORMAL;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.GOOMBA;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.Direction.LEFT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.Direction.RIGHT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.shellKill;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.strikeFrom;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

@Data
@Prototype
@RequiredArgsConstructor
public final class Goomba implements GoombaFamilyEnemy, SlotSuccessor {
    private static final double WHAM_TAIL_OFFSET_PIXELS = 16;
    private static final int BOUNDING_BOX_HEIGHT = 8;
    private static final int BOUNDING_BOX_LEFT_OFFSET = 1;
    private static final int BOUNDING_BOX_TOP_OFFSET = 2;
    private static final int BOUNDING_BOX_WIDTH = 13;
    private static final int MAX_FALL_FIXED_POINT = 64;
    private static final int PIPE_SLIDE_TICKS = 40;
    private static final int PIPE_SLIDE_WALK_ANIMATION_RATE = 2 * FLAT_WALK_ANIMATION_RATE;
    private static final int SQUISH_TICKS = 16;
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(BOUNDING_BOX_WIDTH, BOUNDING_BOX_HEIGHT);
    private static final Dimensions SPRITE_DIMENSIONS = Dimensions.fullTile("Goomba");

    private final GoombaAnimator animator = getBean(GoombaAnimator.class);
    private final WalkAnimationClock walkClock = new WalkAnimationClock();
    private final LevelObjectType type = GOOMBA;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private EnemyKnockMotion whamMotion;
    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private GoombaMode mode = NORMAL;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private boolean adoptedSlot;
    private boolean expired;
    private boolean facingRight;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private boolean squished;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int hitCooldownTicks;
    private int pipeSlideTicksRemaining;
    private int slopeFollowPixels;
    private int squishTicksRemaining;
    private int walkFrameIndex;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data
            .getEnum(GoombaMode.class, MODE_ATTRIBUTE)
            .orElse(NORMAL);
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

    /**
     * Starts the Goomba at {@code start}, sliding out of a side pipe towards the given side: for a while it only moves
     * sideways and animates, drawn behind the pipe, with no gravity, no terrain and no bouncing off other objects.
     * See kb/dynamic-entities.md, "Goomba pipe".
     */
    public void slideOutOfAPipe(
        final PixelPosition start,
        final boolean towardsTheRight
    ) {
        position = start;
        facingRight = towardsTheRight;
        pipeSlideTicksRemaining = PIPE_SLIDE_TICKS;
    }

    public boolean isSlidingOutOfAPipe() {
        return pipeSlideTicksRemaining > 0 && !isDefeated();
    }

    @Override
    public boolean bouncesOffOtherObjects() {
        return !isSlidingOutOfAPipe();
    }

    @Override
    public float getBaseDepth() {
        return isSlidingOutOfAPipe() ? Z_DEPTH_ENEMY_IN_PIPE : baseDepth;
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
        if (!adoptedSlot && !isSlidingOutOfAPipe()) {
            faceClosestPlayer();
        }

        spriteGeometry = animator.buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);

        positionSprite();
    }

    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (!isHittable()) {
            return;
        }
        squished = true;
        squishTicksRemaining = SQUISH_TICKS;
        pendingScoreReward = levelScenePlayer.nextKillChainReward();
        // A squashed Goomba stops moving horizontally.
        velocity = velocity.withX(0);
        animator.applyCurrentFrame(this);
        levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        getSoundPlayer().play(ENEMY_STOMP);
    }

    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (!isHittable()) {
            return;
        }
        final double playerX = levelScenePlayer.getPosition().getX();
        final boolean playerOnTheLeft = playerX + SPRITE_SIZE_PIXELS / 2.0 < position.x() + SPRITE_SIZE_PIXELS / 2.0;
        whamMotion = strikeFrom(playerOnTheLeft ? LEFT : RIGHT);
        pendingScoreReward = levelScenePlayer.currentKillChain();
        getSoundPlayer().play(KOOPA_SHELL);

        // Put the flash on the side the Goomba is actually on, so it always lands between the two rather
        // than off the player's far shoulder. Keying off which side was struck rather than off the
        // player's facing keeps it right even when the two disagree - the tail sweeps through a full arc.
        // So a Goomba can legitimately be clipped behind a player who is already turning away.
        final double tailSideOffset = playerOnTheLeft ? WHAM_TAIL_OFFSET_PIXELS : -WHAM_TAIL_OFFSET_PIXELS;
        getBean(TailAttackFlashMotionManager.class).spawn(
            gameEngine,
            of(
                playerX + tailSideOffset,
                levelScenePlayer.getPosition().getY() + WHAM_TAIL_OFFSET_PIXELS
            )
        );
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
    public boolean isHittable() {
        return !squished && whamMotion == null && hitCooldownTicks == 0;
    }

    @Override
    public boolean isDefeated() {
        return squished || whamMotion != null;
    }

    @Override
    public boolean hasAdoptedASlot() {
        return adoptedSlot;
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
        final AxisAlignedBoundingBox otherBounds = other.getBounds();
        final double otherCenterX = (otherBounds.left() + otherBounds.right()) / 2.0;
        facingRight = otherCenterX < position.x() + SPRITE_SIZE_PIXELS / 2.0;
    }

    @Override
    public void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (squished || whamMotion != null) {
            return;
        }
        whamMotion = shellKill(knockXVelocityFixedPoint);
    }

    @Override
    public void knockOutByFireball(final int knockXVelocityFixedPoint) {
        if (squished || whamMotion != null) {
            return;
        }
        whamMotion = new EnemyKnockMotion(new FixedPointVelocity(
            knockXVelocityFixedPoint,
            FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT
        ));
    }

    @Override
    public void faceClosestPlayer() {
        final double center = position.x() + SPRITE_SIZE_PIXELS / 2.0;
        facingRight = gameEngine
            .getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(closestPlayer -> closestPlayer.getPosition().getX() + SPRITE_SIZE_PIXELS / 2.0 >= center)
            .orElse(false);
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }

        // The hit cooldown runs down whatever state the Goomba is in, so it is decremented before any of
        // the state branches below.
        if (hitCooldownTicks > 0) {
            hitCooldownTicks--;
        }

        if (whamMotion != null) {
            tickDeathByTailAttack();
            return;
        }

        if (squished) {
            tickSquish();
            return;
        }

        if (isSlidingOutOfAPipe()) {
            tickPipeSlide();
            return;
        }

        // Facing IS direction
        velocity = velocity.directedX(facingRight, walkSpeedFixedPoint(facingRight));
        final boolean rising = velocity.rising();

        moveHorizontally();
        moveVertically();
        advanceWalkFrame(walkAnimationRate(facingRight));
        applyGravity();
        if (isOnABumpedBlock(rising)) {
            onBumpedFromBelow();
            return;
        }
        positionSprite();
    }

    /** A block bumped from below kills the Goomba for a flat 100 points, thrown away from the closest player. */
    public void onBumpedFromBelow() {
        whamMotion = new EnemyKnockMotion(isClosestPlayerOnTheLeft() ? LEFT : RIGHT);
        pendingScoreReward = SCORE_100;
        getSoundPlayer().play(KOOPA_SHELL);
        positionSprite();
    }

    private boolean isClosestPlayerOnTheLeft() {
        final double center = position.x() + SPRITE_SIZE_PIXELS / 2.0;
        return gameEngine
            .getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(closestPlayer -> closestPlayer.getPosition().getX() + SPRITE_SIZE_PIXELS / 2.0 < center)
            .orElse(false);
    }

    private void tickSquish() {
        moveVertically();
        applyGravity();
        positionSprite();

        squishTicksRemaining--;
        if (squishTicksRemaining <= 0) {
            setExpired(true);
        }
    }

    private void tickDeathByTailAttack() {
        whamMotion.advance();
        position = position.stepped(whamMotion.getStepVelocity());
        positionSprite();
    }

    private void tickPipeSlide() {
        pipeSlideTicksRemaining--;
        velocity = velocity.directedX(facingRight, WALK_SPEED_FIXED_POINT);
        position = position.steppedX(velocity);
        advanceWalkFrame(PIPE_SLIDE_WALK_ANIMATION_RATE);
        positionSprite();
    }

    @Override
    public void advanceWalkFrame(final int rate) {
        if (!walkClock.advance(rate)) {
            return;
        }
        walkFrameIndex = (walkFrameIndex + 1) % animator.walkFrameCount(this);
        animator.applyCurrentFrame(this);
    }

    @Override
    public void moveHorizontally() {
        final PixelPosition proposed = position.steppedX(velocity);
        if (isWallAhead(proposed)) {
            facingRight = !facingRight;
            return;
        }
        position = proposed;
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

    private void applyGravity() {
        velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
    }

    private void positionSprite() {
        final WorldOffset worldOffset = pixelToWorldOffset(position);
        if (worldOffset == null) {
            return;
        }

        // Sprites are drawn after the tile layers whatever their depth. Only in the layers' bucket does the depth put
        // the sliding Goomba behind the pipe, as for the pipe plants; every other sprite stays in front of the layers.
        spriteGeometry.setQueueBucket(isSlidingOutOfAPipe() ? Transparent : Translucent);

        // A tail-struck Goomba is drawn vertically flipped. The quad's origin is
        // its bottom-left corner, so a negative Y scale mirrors it about that edge and hangs it below the
        // anchor; lifting the translation by one quad height puts it back over the same ground. Enemy
        // sprites already render with face culling off, which is what a negative scale needs.
        final boolean upsideDown = whamMotion != null && whamMotion.isUpsideDown();
        final float quadHeight = getSpriteDimensions().height();
        spriteGeometry.setLocalScale(1f, upsideDown ? -1f : 1f, 1f);
        getScreenPixelGrid()
            .place(
                spriteGeometry,
                worldOffset.x(),
                upsideDown ? worldOffset.y() + quadHeight : worldOffset.y(),
                worldOffset.z()
            );
    }
}
