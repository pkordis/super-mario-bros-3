package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.game.level.portal.PortalPlacementRules;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import house.x1337.app.smb3.model.repository.ObjectPlacementRecord;
import house.x1337.app.smb3.model.service.TileMoveSummary;
import house.x1337.app.smb3.repository.LevelSceneRepository;
import house.x1337.app.smb3.util.converter.LevelSceneConverter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static house.x1337.app.smb3.enumeration.LevelType.TOAD_HOUSE;
import static java.lang.System.currentTimeMillis;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class LevelSceneService implements LevelSceneConverter, TileDependentService, PortalPlacementRules {
    private final LevelSceneRepository levelSceneRepository;
    private final TileService tileService;
    private final PortalService portalService;
    private final LevelObjectService levelObjectService;

    /**
     * Saves the scene as a fortress or a plain scene, as {@code levelScene} says. The Toad House stays the Toad House:
     * only {@link #setToadHouse} sets or clears that type.
     */
    public void save(final LevelScene levelScene) {
        final LevelSceneRecord levelSceneRecord = normalize(toLevelSceneRecord(levelScene));
        levelSceneRecord.setUpdatedAt(currentTimeMillis());
        final boolean toadHouse = findTypeOf(levelSceneRecord.getId()) == TOAD_HOUSE;
        levelSceneRecord.setType(toadHouse ? TOAD_HOUSE : levelScene.getType() == FORTRESS ? FORTRESS : DEFAULT);
        levelSceneRepository.upsert(levelSceneRecord);
        portalService.replaceAll(levelSceneRecord.getId(), levelScene.getPortals());
        log.info(
            "Saved scene: id={}, title={}, updatedAt={}",
            levelSceneRecord.getId(),
            levelSceneRecord.getTitle(),
            levelSceneRecord.getUpdatedAt()
        );
    }

    public Optional<LevelScene> findLastEdited() {
        final Optional<LevelSceneRecord> record = levelSceneRepository.findLastEdited();
        return record.map(levelSceneRecord -> {
            final LevelScene levelScene = withPortals(toLevelScene(levelSceneRecord));
            log.info(
                "Loaded last edited scene: id={}, title={}, updatedAt={}",
                levelScene.getId(),
                levelScene.getTitle(),
                levelScene.getUpdatedAt()
            );
            return levelScene;
        });
    }

    public List<LevelScene> findPage(final int offset, final int pageSize) {
        return levelSceneRepository.findPage(offset, pageSize)
            .stream()
            .map(this::toLevelScene)
            .map(this::withPortals)
            .toList();
    }

    public Optional<LevelScene> findById(final String id) {
        return levelSceneRepository.findById(id)
            .map(this::toLevelScene)
            .map(this::withPortals);
    }

    public Map<String, String> findTitlesById() {
        return levelSceneRepository.findTitlesById();
    }

    public Optional<String> findToadHouseId() {
        return levelSceneRepository.findIdsByType(TOAD_HOUSE).stream().findFirst();
    }

    /** @return the titles of the stored scenes that are not the Toad House, by id */
    public Map<String, String> findDefaultTitlesById() {
        final Map<String, String> titles = new HashMap<>(findTitlesById());
        levelSceneRepository.findIdsByType(TOAD_HOUSE).forEach(titles::remove);
        return titles;
    }

    /** @return the scene every Toad House Level runs, if one is set */
    public Optional<LevelScene> findToadHouse() {
        return findToadHouseId().flatMap(this::findById);
    }

    public LevelType findTypeOf(final String id) {
        return Optional.ofNullable(id)
            .flatMap(levelSceneRepository::findById)
            .map(LevelSceneRecord::getType)
            .orElse(DEFAULT);
    }

    /**
     * Makes the stored scene {@code id} the one Toad House scene; the one it replaces, if any, becomes a plain scene.
     * Both keep their {@code updatedAt}.
     *
     * @return whether a scene with that id is stored
     */
    public boolean setToadHouse(final String id) {
        final Optional<LevelSceneRecord> stored = levelSceneRepository.findById(id);
        if (stored.isEmpty()) {
            return false;
        }
        for (final String previous : levelSceneRepository.findIdsByType(TOAD_HOUSE)) {
            if (!previous.equals(id)) {
                levelSceneRepository.findById(previous).ifPresent(record -> {
                    record.setType(DEFAULT);
                    levelSceneRepository.upsert(record);
                });
            }
        }
        final LevelSceneRecord record = stored.get();
        record.setType(TOAD_HOUSE);
        levelSceneRepository.upsert(record);
        log.info("Set the Toad House scene: id={}, title={}", id, record.getTitle());
        return true;
    }

    public void delete(final String id) {
        levelSceneRepository.delete(id);
        portalService.deleteByLevelSceneId(id);
        log.info("Deleted scene: id={}", id);
    }

    public TileMoveSummary countTileCellsOutside(final int tileId, final LevelSceneLayerType target) {
        return relocateTile(tileId, target, false);
    }

    /**
     * In every stored scene, moves each cell holding the tile in a layer other than {@code target} into the same
     * cell of {@code target}, overwriting what that cell held, and clears it where it was. A changed scene is saved
     * with its {@code updatedAt} untouched, so the scene the editor reopens at start stays the same.
     */
    public TileMoveSummary moveTile(final int tileId, final LevelSceneLayerType target) {
        final TileMoveSummary summary = relocateTile(tileId, target, true);
        log.info("Moved tile {} to the {} layer: {}", tileId, target, summary);
        return summary;
    }

    /**
     * In the stored scene {@code id}, puts the tile {@code toId} in every cell holding {@code fromId}, and saves the
     * scene if it changed, with its {@code updatedAt} untouched.
     *
     * @return the cells changed
     */
    public int replaceTile(
        final String id,
        final int fromId,
        final int toId
    ) {
        final Optional<LevelSceneRecord> stored = levelSceneRepository.findById(id);
        if (stored.isEmpty()) {
            return 0;
        }
        final LevelSceneRecord record = normalize(stored.get());
        int replaced = 0;
        for (final LevelSceneLayerData layer : record.getLayers().values()) {
            replaced += replaceTileIds(fromId, toId, layer.getTileIds());
        }
        if (replaced > 0) {
            levelSceneRepository.upsert(record);
            dropDetachedWarpPortals(record);
            log.info("Replaced tile {} with {} in scene {}: {} cell(s)", fromId, toId, id, replaced);
        }
        return replaced;
    }

    /**
     * Puts the stamp made from tile {@code tileId} wherever the stored scene shows that tile: each such cell is emptied
     * and the stamp placed on the NPC layer at it, unless it is already placed there. A scene without an NPC layer is
     * left as it is.
     *
     * @param enemyStampId  the enemy stamp, or {@code null} when the tile became an object
     * @param objectStampId the object stamp, or {@code null} when the tile became an enemy
     * @return the cells changed
     */
    public int replaceTileWithStamp(
        final String id,
        final int tileId,
        final String enemyStampId,
        final String objectStampId
    ) {
        final Optional<LevelSceneRecord> stored = levelSceneRepository.findById(id);
        if (stored.isEmpty()) {
            return 0;
        }
        final LevelSceneRecord record = normalize(stored.get());
        final Optional<LevelSceneLayerData> npcLayer = record.getLayers().values().stream()
            .filter(layer -> layer.getType() == LevelSceneLayerType.NON_PLAYABLE_CHARACTERS)
            .findFirst();
        if (npcLayer.isEmpty()) {
            return 0;
        }
        final List<Coordinates> cells = new ArrayList<>();
        for (final LevelSceneLayerData layer : record.getLayers().values()) {
            cells.addAll(takeOut(tileId, layer.getTileIds(), record.getColumns()));
        }
        if (cells.isEmpty()) {
            return 0;
        }
        final LevelSceneLayerData npcs = npcLayer.get();
        if (npcs.getEnemyPlacements() == null) {
            npcs.setEnemyPlacements(new ArrayList<>());
        }
        if (npcs.getObjectPlacements() == null) {
            npcs.setObjectPlacements(new ArrayList<>());
        }
        for (final Coordinates cell : cells) {
            if (enemyStampId != null) {
                final EnemyPlacementRecord enemy = new EnemyPlacementRecord(
                    enemyStampId, cell.x() * TILE_SPRITE_SIZE, cell.y() * TILE_SPRITE_SIZE);
                if (!npcs.getEnemyPlacements().contains(enemy)) {
                    npcs.getEnemyPlacements().add(enemy);
                }
            } else {
                final ObjectPlacementRecord object = new ObjectPlacementRecord(objectStampId, cell.x(), cell.y(), null);
                if (!npcs.getObjectPlacements().contains(object)) {
                    npcs.getObjectPlacements().add(object);
                }
            }
        }
        levelSceneRepository.upsert(record);
        log.info("Put stamp {} in place of tile {} in scene {}: {} cell(s)",
            enemyStampId != null ? enemyStampId : objectStampId, tileId, id, cells.size());
        return cells.size();
    }

    private TileMoveSummary relocateTile(final int tileId, final LevelSceneLayerType target, final boolean save) {
        int scenes = 0;
        int cells = 0;
        for (final String id : levelSceneRepository.findTitlesById().keySet()) {
            final Optional<LevelSceneRecord> stored = levelSceneRepository.findById(id);
            if (stored.isEmpty()) {
                continue;
            }
            // The normalized copy has a full array per layer, and arrays of its own, so counting changes nothing
            final LevelSceneRecord record = normalize(stored.get());
            final int moved = relocateTileIn(record, tileId, target);
            if (moved > 0) {
                scenes++;
                cells += moved;
                if (save) {
                    levelSceneRepository.upsert(record);
                    dropDetachedWarpPortals(record);
                }
            }
        }
        return new TileMoveSummary(scenes, cells);
    }

    private int relocateTileIn(final LevelSceneRecord record, final int tileId, final LevelSceneLayerType target) {
        final int[] targetIds = record.getLayers().get(target.name()).getTileIds();
        int moved = 0;
        for (final LevelSceneLayerData layer : record.getLayers().values()) {
            moved = tryMoveTile(tileId, targetIds, moved, layer.getType() == target, layer.getTileIds());
        }
        return moved;
    }

    @Override
    public TilesProvider getTilesProvider() {
        return tileService;
    }

    /** Deletes the stored warp note block portals whose cell no longer holds a warp note block. */
    private void dropDetachedWarpPortals(final LevelSceneRecord record) {
        final List<Portal> stored = portalService.findByLevelSceneId(record.getId());
        if (stored == null || stored.stream().noneMatch(this::isBlockBound)) {
            return;
        }
        final int[] tileIds = record.getLayers().get(INTERACTIVE_OBJECTS.name()).getTileIds();
        final List<Portal> kept = stored.stream()
            .filter(portal -> !isBlockBound(portal) || holdsWarpNoteBlock(record, tileIds, portal.getCoordinates()))
            .toList();
        if (kept.size() < stored.size()) {
            portalService.replaceAll(record.getId(), kept);
            log.info("Removed {} warp portal(s) left without their block in scene {}", stored.size() - kept.size(),
                record.getId());
        }
    }

    private boolean holdsWarpNoteBlock(
        final LevelSceneRecord record,
        final int[] tileIds,
        final Coordinates cell
    ) {
        if (cell.x() < 0 || cell.y() < 0 || cell.x() >= record.getColumns() || cell.y() >= record.getRows()) {
            return false;
        }
        return tileService.findById(tileIds[cell.y() * record.getColumns() + cell.x()])
            .filter(levelObjectService::isWarpNoteBlock)
            .isPresent();
    }

    private LevelScene withPortals(final LevelScene levelScene) {
        levelScene.setPortals(portalService.findByLevelSceneId(levelScene.getId()));
        return levelScene;
    }
}
