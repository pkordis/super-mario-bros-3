package house.x1337.app.smb3.game.object.level.block.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.object.level.block.WoodBlockBump;
import house.x1337.app.smb3.game.object.level.block.animation.WoodBlockBounceAnimation;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.RIGHT;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.UP;

/**
 * Runs the wood blocks' bumps, one per block at a time. A block the player runs into bumps away from them, strikes the
 * enemies in its way at the bump's peak as a tail would, and pushes the player back again as it ends if they are still
 * against it. A block struck by a tail or a kicked shell bumps up and knocks what stands on it. See
 * {@code kb/wood-block.md}.
 *
 * <p>It updates after every other manager, so the enemies are all in the active-object grid when the peak strikes
 * them.
 */
@Singleton
public final class WoodBlockBounceMotionManager implements BlockMotionManager {
    private static final int BUMP_REACH_PIXELS = 10;

    private final List<WoodBlockBump> activeBumps = new ArrayList<>();

    @Override
    public void update() {
        // A bump that ends here stays listed until postCollision, so it still counts as a bump for the whole tick
        for (final WoodBlockBump bump : activeBumps) {
            final WoodBlockBounceAnimation animation = bump.animation();
            if (animation.isExpired()) {
                continue;
            }
            animation.tick();
            if (animation.isAtPeak()) {
                bump.bumper().ifPresent(bumper -> strikeTheEnemiesInTheWay(bumper, animation));
            }
            if (animation.isExpired()) {
                bump.bumper().ifPresent(bumper -> pushBackIfStillAgainst(bumper, animation));
                animation.detach();
            }
        }
    }

    @Override
    public void postCollision() {
        activeBumps.removeIf(bump -> bump.animation().isExpired());
    }

    @Override
    public boolean updatesLast() {
        return true;
    }

    public void spawnBumpUp(
        final GameEngine gameEngine,
        final Coordinates offset,
        final ColorVariant colorVariant,
        final LevelSceneObjectAnimatorSingleTiled<?> animator
    ) {
        spawn(gameEngine, offset, colorVariant, animator, UP, Optional.empty());
    }

    /** Bumps the block away from the player who ran into its side, and pushes the player back the way they came. */
    public void spawnSideBump(
        final GameEngine gameEngine,
        final Coordinates offset,
        final ColorVariant colorVariant,
        final LevelSceneObjectAnimatorSingleTiled<?> animator,
        final LevelScenePlayer bumper,
        final BlockBounceDirection direction
    ) {
        spawn(gameEngine, offset, colorVariant, animator, direction, Optional.of(bumper));
        bumper.pushOffBumpedBlockSide(direction.opposite());
    }

    public boolean isBounceActiveAt(final Coordinates offset) {
        return activeBumps
            .stream()
            .anyMatch(bump -> bump.isAt(offset));
    }

    /** Only a bump up knocks what stands on the block. */
    @Override
    public boolean isBlockBumpActiveAt(final Coordinates cell) {
        return activeBumps
            .stream()
            .anyMatch(bump -> bump.isAt(cell) && bump.animation().getDirection() == UP);
    }

    @Override
    public void reset() {
        activeBumps
            .stream()
            .map(WoodBlockBump::animation)
            .filter(animation -> !animation.isExpired())
            .forEach(WoodBlockBounceAnimation::detach);
        activeBumps.clear();
    }

    private void spawn(
        final GameEngine gameEngine,
        final Coordinates offset,
        final ColorVariant colorVariant,
        final LevelSceneObjectAnimatorSingleTiled<?> animator,
        final BlockBounceDirection direction,
        final Optional<LevelScenePlayer> bumper
    ) {
        if (isBounceActiveAt(offset)) {
            return;
        }
        final WoodBlockBounceAnimation animation = getBean(
            WoodBlockBounceAnimation.class,
            gameEngine,
            offset,
            colorVariant
        );
        animation.configure(animator, direction);
        activeBumps.add(new WoodBlockBump(animation, bumper));
    }

    private void strikeTheEnemiesInTheWay(
        final LevelScenePlayer bumper,
        final WoodBlockBounceAnimation animation
    ) {
        bumper
            .getGameEngine()
            .getActiveObjectGrid()
            .resolveTailAttack(bumper, animation.getBounds());
    }

    /**
     * The bump ends with the block back in place. A player still within a bump's reach of it on their side is pushed
     * back again and drawn to the edge of their tile column.
     */
    private void pushBackIfStillAgainst(
        final LevelScenePlayer bumper,
        final WoodBlockBounceAnimation animation
    ) {
        final AxisAlignedBoundingBox block = animation.getBounds();
        final double reach = animation.getDirection() == RIGHT ? -BUMP_REACH_PIXELS : BUMP_REACH_PIXELS;
        final AxisAlignedBoundingBox reached = new AxisAlignedBoundingBox(
            block.left() + reach,
            block.top(),
            block.right() + reach,
            block.bottom()
        );
        if (bumper.getRuntimeState().isDying() || bumper.getRuntimeState().isInPipe()
            || !reached.intersects(bumper.getObjectCollisionBounds())) {
            return;
        }
        bumper.pushOffBumpedBlockSide(animation.getDirection().opposite());
        bumper.alignToTheTileEdge();
    }
}
