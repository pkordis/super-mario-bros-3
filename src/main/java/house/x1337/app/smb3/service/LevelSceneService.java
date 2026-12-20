package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.LevelSceneType;
import house.x1337.app.smb3.game.level.portal.PortalPlacementRules;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import house.x1337.app.smb3.model.service.TileMoveSummary;
import house.x1337.app.smb3.repository.LevelSceneRepository;
import house.x1337.app.smb3.util.converter.LevelSceneConverter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelSceneType.FORTRESS;
import static house.x1337.app.smb3.enumeration.LevelSceneType.TOAD_HOUSE;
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

    public LevelSceneType findTypeOf(final String id) {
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
