package house.x1337.app.smb3.game.object.level.enemy.shellbearing.base;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.enemy.base.GroundWalkingEnemy;
import house.x1337.app.smb3.game.object.level.water.WaterDetectingObject;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;

/**
 * The walking body every shell-bearing enemy has: its facing, its walk step, gravity, in water too, and resting on the
 * ground.
 */
public interface ShellBearingEnemyBody extends GroundWalkingEnemy, WaterDetectingObject {
    void setFacingRight(boolean facingRight);
    void setGrounded(boolean grounded);
    void setVelocity(FixedPointVelocity velocity);

    @Override
    default void advanceWalkFrame(final int rate) {
        // Not used
    }

    default boolean isSpriteMirrored() {
        return isFacingRight();
    }

    /** Whether the walker is drawn flipped vertically, as one walking on a ceiling is. */
    default boolean isWalkingUpsideDown() {
        return false;
    }

    /**
     * Where the walker's quad is translated to: shifted back for the mirror, and lifted a tile when it is drawn
     * upside down, since the flip turns the quad about its bottom edge.
     */
    default WorldOffset spriteDrawOffset(final WorldOffset feetAnchor) {
        final float invertedLift = isWalkingUpsideDown() ? TILE_SIZE_GAME_UNITS : 0f;
        return feetAnchor.plus(mirrorCompensation(getSpriteDimensions().width()), invertedLift, 0f);
    }

    default float mirrorCompensation(final float quadWidth) {
        return isSpriteMirrored() ? quadWidth : 0f;
    }

    default WorldOffset positionWalkingSprite() {
        final WorldOffset feetAnchor = pixelToWorldOffset(getPosition());
        if (feetAnchor == null) {
            return null;
        }
        final Geometry spriteGeometry = getSpriteGeometry();
        spriteGeometry.setLocalScale(isSpriteMirrored() ? -1f : 1f, isWalkingUpsideDown() ? -1f : 1f, 1f);
        spriteDrawOffset(feetAnchor).applyTo(spriteGeometry, getScreenPixelGrid());
        return feetAnchor;
    }

    default void stepWalkHorizontally() {
        final PixelPosition proposed = getPosition().steppedX(getVelocity());
        if (isWallAhead(proposed)) {
            setFacingRight(!isFacingRight());
            return;
        }
        setPosition(proposed);
    }

    @Override
    default void onSideCollisionWith(final ActiveLevelObject other) {
        final AxisAlignedBoundingBox otherBounds = other.getBounds();
        final double otherCenterX = (otherBounds.left() + otherBounds.right()) / 2.0;
        setFacingRight(otherCenterX < getPosition().x() + BODY_SIZE_PIXELS / 2.0);
    }

    default void faceClosestPlayer() {
        final PixelPosition position = getPosition();
        final double center = position.x() + BODY_SIZE_PIXELS / 2.0;
        setFacingRight(getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(closestPlayer -> closestPlayer.getPosition().getX() + BODY_SIZE_PIXELS / 2.0 >= center)
            .orElse(false));
    }

    default boolean isClosestPlayerOnTheLeft() {
        final PixelPosition position = getPosition();
        final double center = position.x() + BODY_SIZE_PIXELS / 2.0;
        return getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(closestPlayer -> closestPlayer.getPosition().getX() + BODY_SIZE_PIXELS / 2.0 < center)
            .orElse(false);
    }

    default void restOn(final double groundAlignedY) {
        setPosition(getPosition().withY(groundAlignedY));
        setVelocity(getVelocity().withY(0));
        setGrounded(true);
    }

    /** Gravity for one tick, once the body has moved: it first finds out whether it is now in water. */
    default void applyGravity() {
        detectWater();
        setVelocity(fallingThroughWater(getVelocity(), GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT));
    }
}
