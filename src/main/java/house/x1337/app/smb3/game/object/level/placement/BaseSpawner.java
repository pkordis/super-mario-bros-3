package house.x1337.app.smb3.game.object.level.placement;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.util.CastCapable;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.object.level.ActiveLevelObjectMotionManager.SPAWN_LOOK_AHEAD_LEFT_PIXELS;
import static house.x1337.app.smb3.game.object.level.ActiveLevelObjectMotionManager.SPAWN_LOOK_AHEAD_RIGHT_PIXELS;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;

@Data
@RequiredArgsConstructor
public abstract class BaseSpawner<P extends PlacedEntity> implements GameEngineAware, CastCapable {
    private final List<P> placements = new ArrayList<>();
    private final GameEngine gameEngine;

    private boolean openingScreenSpawned;
    private boolean scrolledLeft;
    private int lastScreenLeft;

    public abstract void spawn();
    public abstract void spawnFrom(final P placed);

    public void spawnPlacementsComingIntoView() {
        if (placements.isEmpty()) {
            return;
        }
        if (!openingScreenSpawned) {
            spawnPlacementsInView();
            return;
        }
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        final int screenLeft = (int) floor(screen.left());
        final int screenRight = (int) floor(screen.right());
        if (screenLeft != lastScreenLeft) {
            scrolledLeft = screenLeft < lastScreenLeft;
            lastScreenLeft = screenLeft;
        }
        final int lookAhead = scrolledLeft
            ? screenLeft - SPAWN_LOOK_AHEAD_LEFT_PIXELS
            : screenRight + SPAWN_LOOK_AHEAD_RIGHT_PIXELS;
        spawnColumn(floorDiv(lookAhead, TILE_SPRITE_SIZE));
    }

    /**
     * Spawns every unspawned placement in the view and its look-ahead margins, as at the start of a level, and starts
     * the look-ahead over from this view.
     */
    public void spawnPlacementsInView() {
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        final int screenLeft = (int) floor(screen.left());
        final int screenRight = (int) floor(screen.right());
        openingScreenSpawned = true;
        lastScreenLeft = screenLeft;
        scrolledLeft = true;
        final int firstColumn = floorDiv(screenLeft - SPAWN_LOOK_AHEAD_LEFT_PIXELS, TILE_SPRITE_SIZE);
        final int lastColumn = floorDiv(screenRight + SPAWN_LOOK_AHEAD_RIGHT_PIXELS, TILE_SPRITE_SIZE);
        for (int column = firstColumn; column <= lastColumn; column++) {
            spawnColumn(column);
        }
    }

    public void spawnColumn(final int column) {
        for (final P placed : placements) {
            if (placed.getCoordinates().x() == column && !placed.isSpawned()) {
                spawnFrom(placed);
            }
        }
    }

    public void clearPlacements() {
        placements.clear();
    }
}
