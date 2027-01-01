package house.x1337.app.smb3.game.object.level.enemy.brother.base;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.base.ClosestPlayerAware;
import house.x1337.app.smb3.game.object.level.enemy.base.GroundWalkingEnemy;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion;
import house.x1337.app.smb3.game.object.level.projectile.ThrownProjectile;
import house.x1337.app.smb3.game.object.level.projectile.BrotherThrownProjectileMotionManager;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.Direction.LEFT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.Direction.RIGHT;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.shellKill;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.strikeFrom;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Math.floor;

/**
 * A brother who walks a patrol, keeps facing the closest player and throws projectiles he holds for a moment first.
 * The family shares the 16 x 32 figure drawn over a tracked 16 x 16 body (its lower half), the facing, the raised arm
 * and the hand, the throw into the shared projectile slots, and how a brother is hurt and dies. Each brother supplies
 * his own patrol and his own projectile. See kb/throwing-brothers.md.
 *
 * <p>{@value #FIGURE_BOX_WIDTH} x {@value #FIGURE_BOX_HEIGHT} is the body's hit box, inset by
 * ({@value #FIGURE_BOX_LEFT_OFFSET}, {@value #FIGURE_BOX_TOP_OFFSET}) from the figure's top-left.
 */
public interface ThrowingBrotherFamilyEnemy extends GroundWalkingEnemy, ClosestPlayerAware {
    int ARM_RAISED_TICKS = 15;
    int FACING_PERIOD_MASK = 15;
    int FIGURE_BOX_HEIGHT = 24;
    int FIGURE_BOX_LEFT_OFFSET = 2;
    int FIGURE_BOX_TOP_OFFSET = 2;
    int FIGURE_BOX_WIDTH = 12;
    int FIGURE_WIDTH_PIXELS = 16;
    int HAND_X_OFFSET_PIXELS = 8;
    int HAND_Y_OFFSET_PIXELS = 3;
    int HEAD_HEIGHT_PIXELS = 16;
    int LOWER_SPRITE_ROW_PIXELS = 24;
    int UPPER_SPRITE_ROW_PIXELS = 8;
    int WALK_FRAME_BIT = 16;
    double WHAM_TAIL_OFFSET_PIXELS = 16;
    DimensionsPixels FIGURE_BOX_PIXELS = new DimensionsPixels(FIGURE_BOX_WIDTH, FIGURE_BOX_HEIGHT);

    int getArmRaisedTicks();
    void setArmRaisedTicks(int ticks);
    EnemyKnockMotion getKnockMotion();
    void setKnockMotion(EnemyKnockMotion knockMotion);
    int getWalkCounter();
    void setFacingRight(boolean facingRight);

    /** The brother's own way of walking, hopping and deciding when to throw, run once a tick after he has moved. */
    void patrol(int levelTicks);

    /** A projectile of his, ready to be put in his hand. */
    ThrownProjectile newProjectile();

    default PixelPosition figureTopLeft() {
        return getPosition().plusY(-HEAD_HEIGHT_PIXELS);
    }

    default PixelPosition handPosition() {
        final int handX = isFacingRight() ? -HAND_X_OFFSET_PIXELS : HAND_X_OFFSET_PIXELS;
        return figureTopLeft().plus(handX, HAND_Y_OFFSET_PIXELS);
    }

    @Override
    default AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            figureTopLeft().plus(FIGURE_BOX_LEFT_OFFSET, FIGURE_BOX_TOP_OFFSET),
            FIGURE_BOX_PIXELS
        );
    }

    @Override
    default DimensionsPixels getBoundsPixels() {
        return FIGURE_BOX_PIXELS;
    }

    @Override
    default double getStompReferenceTop() {
        return figureTopLeft().y();
    }

    @Override
    default void faceClosestPlayer() {
        setFacingRight(isClosestPlayerOnTheRight());
    }

    default boolean isClosestPlayerOnTheRight() {
        final PixelPosition position = getPosition();
        return closestPlayer()
            .map(player -> player.getPosition().getX() >= position.x())
            .orElse(isFacingRight());
    }

    default boolean isArmRaised() {
        return getArmRaisedTicks() > 0;
    }

    default int walkFrameIndex() {
        return (getWalkCounter() & WALK_FRAME_BIT) == 0 ? 0 : 1;
    }

    /** Raises the arm and, if a slot is free and he is on the screen enough, puts a new projectile in his hand. */
    default void throwProjectile() {
        setArmRaisedTicks(ARM_RAISED_TICKS);
        final BrotherThrownProjectileMotionManager projectiles = getBean(BrotherThrownProjectileMotionManager.class);
        if (!projectiles.hasRoom() || isTooFarOffScreenToThrow()) {
            return;
        }
        projectiles.spawn(newProjectile());
    }

    /** By default, a brother throws only while every sprite of his figure is on the screen. */
    default boolean isTooFarOffScreenToThrow() {
        return isAnySpriteOffScreen();
    }

    default boolean isHorizontallyOffScreen() {
        final AxisAlignedBoundingBox screen = getGameEngine().getCameraState().getActiveObjectRegion(0);
        final int dx = (int) floor(getPosition().x()) - (int) floor(screen.left());
        return dx < 0 || dx + FIGURE_WIDTH_PIXELS > screen.right() - screen.left();
    }

    /** Whether either row of the figure's sprites, or either column, is off the screen. */
    default boolean isAnySpriteOffScreen() {
        final AxisAlignedBoundingBox screen = getGameEngine().getCameraState().getActiveObjectRegion(0);
        final int dy = (int) floor(figureTopLeft().y()) - (int) floor(screen.top());
        final boolean verticallyOff = dy + UPPER_SPRITE_ROW_PIXELS < 0
            || dy + LOWER_SPRITE_ROW_PIXELS >= screen.bottom() - screen.top();
        return verticallyOff || isHorizontallyOffScreen();
    }

    @Override
    default boolean isHittable() {
        return getKnockMotion() == null;
    }

    @Override
    default boolean isDefeated() {
        return getKnockMotion() != null;
    }

    @Override
    default void hurt(final LevelScenePlayer levelScenePlayer) {
        if (canHurtPlayer()) {
            levelScenePlayer.getHurtBy(this);
        }
    }

    @Override
    default void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    default void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    default void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (!isHittable()) {
            return;
        }
        setKnockMotion(new EnemyKnockMotion(STILL));
        setVelocity(STILL);
        setPendingScoreReward(levelScenePlayer.nextHighKillChainReward());
        levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        getSoundPlayer().play(KOOPA_SHELL);
    }

    @Override
    default void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (!isHittable()) {
            return;
        }
        final double playerX = levelScenePlayer.getPosition().getX();
        final boolean playerOnTheLeft = playerX < getPosition().x();
        setKnockMotion(strikeFrom(playerOnTheLeft ? LEFT : RIGHT));
        setPendingScoreReward(levelScenePlayer.currentKillChain());
        getSoundPlayer().play(KOOPA_SHELL);
        final double tailSideOffset = playerOnTheLeft ? WHAM_TAIL_OFFSET_PIXELS : -WHAM_TAIL_OFFSET_PIXELS;
        getBean(TailAttackFlashMotionManager.class).spawn(
            getGameEngine(),
            of(playerX + tailSideOffset, levelScenePlayer.getPosition().getY() + WHAM_TAIL_OFFSET_PIXELS)
        );
    }

    @Override
    default void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (isHittable()) {
            setKnockMotion(shellKill(knockXVelocityFixedPoint));
        }
    }

    @Override
    default void knockOutByFireball(final int knockXVelocityFixedPoint) {
        setKnockMotion(new EnemyKnockMotion(new FixedPointVelocity(
            knockXVelocityFixedPoint,
            FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT
        )));
    }

    @Override
    default DimensionsPixels getFireballHitBox() {
        return FIREBALL_HIT_BOX_TALL;
    }

    default void onBumpedFromBelow() {
        final boolean closestPlayerOnTheLeft = closestPlayer()
            .map(player -> player.getPosition().getX() < getPosition().x())
            .orElse(false);
        setKnockMotion(new EnemyKnockMotion(closestPlayerOnTheLeft ? LEFT : RIGHT));
        setPendingScoreReward(SCORE_100);
        getSoundPlayer().play(KOOPA_SHELL);
    }

    default void tickKnockedOut() {
        final EnemyKnockMotion knockMotion = getKnockMotion();
        knockMotion.advance();
        setPosition(getPosition().stepped(knockMotion.getStepVelocity()));
        positionSprite();
    }

    /**
     * Draws the figure standing on the body's feet, mirrored when he faces right (the art faces left). Upside down,
     * the figure hangs a tile lower, so its art covers the body.
     */
    default void positionSprite() {
        final Geometry spriteGeometry = getSpriteGeometry();
        final WorldOffset feet = pixelToWorldOffset(getPosition());
        if (spriteGeometry == null || feet == null) {
            return;
        }
        final boolean mirrored = isFacingRight();
        final boolean upsideDown = getKnockMotion() != null && getKnockMotion().isUpsideDown();
        final float width = getSpriteDimensions().width();
        final float height = getSpriteDimensions().height();
        spriteGeometry.setLocalScale(mirrored ? -1f : 1f, upsideDown ? -1f : 1f, 1f);
        getScreenPixelGrid()
            .place(
                spriteGeometry,
                mirrored ? feet.x() + width : feet.x(),
                upsideDown ? feet.y() + height - TILE_SIZE_GAME_UNITS : feet.y(),
                feet.z()
            );
    }

    private Optional<LevelScenePlayer> closestPlayer() {
        final PixelPosition position = getPosition();
        return getCollisionGrid().findClosestPlayerTo(position.x(), position.y());
    }
}
