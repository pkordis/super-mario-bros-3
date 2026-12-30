package house.x1337.app.smb3.game.object.level.placement;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.game.object.level.platform.WoodenPlatform;
import house.x1337.app.smb3.game.object.level.platform.WoodenPlatformMotionManager;
import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.service.ObjectStampService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.model.game.Coordinates.of;

/**
 * Spawns the objects placed in a level's NPC layer as the scroll reaches them, the way enemies are spawned: the
 * opening screen's at once, then one look-ahead column a tick. Only wooden platforms do anything in the game yet; the
 * other neutral objects are skipped. A platform is spawned again from its placement after it has been removed.
 */
@Slf4j
@Getter
@Prototype
public final class ObjectSpawner extends BaseSpawner<PlacedObject> {
    private final ObjectStampService objectStampService = getBean(ObjectStampService.class);

    public ObjectSpawner(final GameEngine gameEngine) {
        super(gameEngine);
    }

    /** Reads the level's object placements after dropping the previous level's platforms; nothing spawns yet. */
    @Override
    public void spawn() {
        getMotionManagers(WoodenPlatformMotionManager.class).forEach(WoodenPlatformMotionManager::reset);
        clearPlacements();
        setOpeningScreenSpawned(false);
        final LevelSceneLayer layer = getLevelScene().getNonPlayableCharactersLayer();
        if (layer == null || layer.getObjectPlacements() == null) {
            return;
        }
        layer.getObjectPlacements().forEach(this::record);
    }

    private void record(final ObjectPlacement placement) {
        final Optional<ObjectStamp> stamp = objectStampService
            .findById(placement.stampId())
            .filter(ObjectStamp::isWellFormed);
        if (stamp.isEmpty()) {
            log.warn("Object placement at col={}, row={} names no usable stamp ({}); nothing spawned.",
                placement.column(), placement.row(), placement.stampId());
            return;
        }
        if (!stamp.get().isFreeFallingWoodenPlatform()) {
            log.debug("Object placement at col={}, row={} is a {}, which does nothing in the game yet.",
                placement.column(), placement.row(), stamp.get().getObjectType());
            return;
        }
        final MultiTileArea cells = stamp.get().cellsOf(placement);
        getPlacements().add(new PlacedObject(stamp.get(), placement, of(cells.column(), cells.row())));
    }

    @Override
    public void spawnFrom(final PlacedObject placed) {
        final WoodenPlatform platform = getBean(WoodenPlatform.class, getGameEngine(), placed.getCoordinates());
        platform.dress(placed.getStamp().getTiles(), placed.getPlacement().behaviour());
        platform.setOnRemoval(placed::release);
        getMotionManagers(WoodenPlatformMotionManager.class).forEach(manager -> manager.spawn(platform));
        placed.markSpawned();
    }
}
