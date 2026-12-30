package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;

/**
 * Drives the placed platforms of one kind in the running level. A platform's first tick only brings it into the
 * scene. One that has fallen below the level or gone off the screen is removed, and its placement given back so that
 * it comes back when the scroll reaches it again, as an enemy does. While {@code keepingPlatformsNearTheirPlacement},
 * a platform off the screen is removed only once its placement is off the screen too. See kb/wooden-platform.md,
 * "Off-screen removal".
 */
@Getter
public abstract class PlacedPlatformMotionManager<E extends PlacedPlatform> implements MovingSolidMotionManager<E> {
    private final List<E> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();

    @Setter
    private boolean keepingPlatformsNearTheirPlacement;

    @Override
    public void update() {
        if (activeInstances.isEmpty()) {
            return;
        }
        final GameEngine gameEngine = activeInstances.getFirst().getGameEngine();
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        final Iterator<E> iterator = activeInstances.iterator();
        while (iterator.hasNext()) {
            final E platform = iterator.next();
            if (!platform.isSpawnedIntoScene()) {
                platform.spawnIntoScene();
                continue;
            }
            if (platform.hasFallenBelowTheLevel() || isOffTheScreenForGood(platform, screen)) {
                platform.detach();
                platform.getOnRemoval().run();
                iterator.remove();
                continue;
            }
            platform.motionUpdate();
        }
    }

    @Override
    public void updateWhileHalted() {
        activeInstances.forEach(PlacedPlatform::holdStill);
    }

    @Override
    public void interpolateVisualPositions(final double alpha) {
        activeInstances.forEach(platform -> platform.placeSprite(alpha));
    }

    @Override
    public void reset() {
        activeInstances.forEach(ActiveLevelObject::detach);
        activeInstances.clear();
    }

    @Override
    public void bringSpawnedIntoScene() {
        activeInstances.forEach(PlacedPlatform::spawnIntoScene);
    }

    public void spawn(final E platform) {
        activeInstances.add(platform);
    }

    private boolean isOffTheScreenForGood(final E platform, final AxisAlignedBoundingBox screen) {
        if (!isPastTheDeletionEdge(platform, screen)) {
            return false;
        }
        return !keepingPlatformsNearTheirPlacement
            || isPastTheDeletionEdge((double) platform.getOffset().x() * TILE_SPRITE_SIZE, screen);
    }
}
