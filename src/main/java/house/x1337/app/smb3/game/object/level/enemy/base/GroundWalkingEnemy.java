package house.x1337.app.smb3.game.object.level.enemy.base;

import house.x1337.app.smb3.game.object.level.SlopeFollowingCapable;
import house.x1337.app.smb3.model.game.collision.SlopeProfile;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;

/**
 * The world-collision probes and shared constants every enemy that walks on the terrain needs. The ground probes,
 * slopes included, come from {@link SlopeFollowingCapable}, which the walking power-ups share.
 *
 * <p>Deliberately a mixin rather than something pushed up to {@code ActiveLevelObject}: world collision
 * is composed into the entities that need it, a decision already made and paid for (a {@code SuperLeaf} ignores
 * tiles entirely, a {@code SuperMushroom} does not). This is the same idea one level down - shared by the ground
 * walkers, imposed on nothing else.
 */
public interface GroundWalkingEnemy extends EnemyLevelObject, SlopeFollowingCapable {
    boolean isFacingRight();
    void advanceWalkFrame(int rate);

    default void advanceWalkFrame() {
        advanceWalkFrame(TICKS_PER_WALK_FRAME);
    }

    default int walkSpeedFixedPoint(final boolean facingRight) {
        return findSlopeUnderfoot()
            .filter(slope -> slope.isUphillFor(facingRight))
            .map(SlopeProfile::enemyUphillWalkSpeed)
            .orElse(WALK_SPEED_FIXED_POINT);
    }

    /**
     * @return how fast the walk cycle runs for a walker facing that way, in 256ths of a step per tick: faster
     *         uphill, slower downhill, {@value #FLAT_WALK_ANIMATION_RATE} on the flat or in the air
     */
    default int walkAnimationRate(final boolean facingRight) {
        if (!isGrounded()) {
            return FLAT_WALK_ANIMATION_RATE;
        }
        return findSlopeUnderfoot()
            .map(slope -> slope.enemyWalkAnimationRate(facingRight))
            .orElse(FLAT_WALK_ANIMATION_RATE);
    }

    /**
     * @param proposed the position the enemy is about to move to
     * @return {@code true} if a solid tile sits over its head there
     */
    default boolean isCeilingAbove(final PixelPosition proposed) {
        final int centerColumn = getPosition().plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int headRow = proposed.row();
        return getCollisionGrid().isWallOrCeilingSolidTile(of(centerColumn, headRow));
    }

    /**
     * Whether a block bumped from below is under the enemy's feet, or over its head while it rises.
     *
     * @param rising whether the enemy moved up on this tick's move
     */
    default boolean isOnABumpedBlock(final boolean rising) {
        final PixelPosition position = getPosition();
        final int centerColumn = position.plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int row = rising ? position.row() : position.plusY(BODY_SIZE_PIXELS).row();
        return getCollisionGrid().isBlockBumpActiveAt(of(centerColumn, row));
    }

    private Optional<SlopeProfile> findSlopeUnderfoot() {
        final int centreX = (int) floor(getPosition().x() + BODY_SIZE_PIXELS / 2.0);
        final int feetY = (int) floor(getPosition().y()) + BODY_SIZE_PIXELS;
        return getCollisionGrid()
            .findSlopeAt(of(floorDiv(centreX, TILE_SPRITE_SIZE), floorDiv(feetY, TILE_SPRITE_SIZE)));
    }
}
