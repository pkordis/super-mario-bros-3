package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;
import house.x1337.app.smb3.model.service.TileMoveSummary;
import house.x1337.app.smb3.repository.WorldMapRepository;
import house.x1337.app.smb3.util.converter.WorldMapConverter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static java.lang.System.currentTimeMillis;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class WorldMapService implements WorldMapConverter, TileDependentService {
    private final WorldMapRepository worldMapRepository;
    private final TileService tileService;
    private final LevelService levelService;

    public void save(final WorldMap worldMap) {
        if (!isWorldMapMusic(worldMap.getBackgroundMusic())) {
            throw new IllegalArgumentException(
                worldMap.getBackgroundMusic() + " is not a looping world map track."
            );
        }
        final WorldMapRecord record = toWorldMapRecord(worldMap);
        record.setUpdatedAt(currentTimeMillis());
        worldMapRepository.upsert(record);
        worldMap.setUpdatedAt(record.getUpdatedAt());
        log.info(
            "Saved world map: id={}, title={}, updatedAt={}",
            record.getId(),
            record.getTitle(),
            record.getUpdatedAt()
        );
    }

    public boolean isWorldMapMusic(final MusicTrack track) {
        return track == null || (track.getContext() == WORLD_MAP && track.isLooping());
    }

    public Optional<WorldMap> findLastEdited() {
        return worldMapRepository.findLastEdited().map(this::toWorldMap);
    }

    public List<WorldMap> findPage(final int offset, final int pageSize) {
        return worldMapRepository.findPage(offset, pageSize).stream().map(this::toWorldMap).toList();
    }

    public Optional<WorldMap> findById(final String id) {
        return worldMapRepository.findById(id).map(this::toWorldMap);
    }

    public Map<String, String> findTitlesById() {
        return worldMapRepository.findTitlesById();
    }

    public void delete(final String id) {
        worldMapRepository.delete(id);
        levelService.deleteByWorldMapId(id);
        log.info("Deleted world map: id={}", id);
    }

    public TileMoveSummary countTileCellsOutside(final int tileId, final WorldMapLayerType target) {
        return relocateTile(tileId, target, false);
    }

    /**
     * In every stored map, moves each cell holding the tile in a layer other than {@code target} into the same cell
     * of {@code target}, overwriting what that cell held, and clears it where it was. A changed map is saved with its
     * {@code updatedAt} untouched, so the map the editor reopens at start stays the same.
     */
    public TileMoveSummary moveTile(final int tileId, final WorldMapLayerType target) {
        final TileMoveSummary summary = relocateTile(tileId, target, true);
        log.info("Moved tile {} to the {} world map layer: {}", tileId, target, summary);
        return summary;
    }

    /**
     * In the stored map {@code id}, puts the tile {@code toId} in every cell holding {@code fromId}, and saves the
     * map if it changed, with its {@code updatedAt} untouched.
     *
     * @return the cells changed
     */
    public int replaceTile(
        final String id,
        final int fromId,
        final int toId
    ) {
        final Optional<WorldMapRecord> stored = worldMapRepository.findById(id);
        if (stored.isEmpty()) {
            return 0;
        }
        final WorldMapRecord record = normalize(stored.get());
        int replaced = 0;
        for (final WorldMapLayerData layer : record.getLayers().values()) {
            replaced += replaceTileIds(fromId, toId, layer.getTileIds());
        }
        if (replaced > 0) {
            worldMapRepository.upsert(record);
            log.info("Replaced tile {} with {} in world map {}: {} cell(s)", fromId, toId, id, replaced);
        }
        return replaced;
    }

    @Override
    public TilesProvider getTilesProvider() {
        return tileService;
    }

    /**
     * Puts the NPC made from tile {@code tileId} wherever the stored map shows that tile: each such cell is emptied and
     * the NPC placed on Active Map Objects at it, unless it is already placed there.
     *
     * @return the cells changed
     */
    public int replaceTileWithNpc(
        final String id,
        final int tileId,
        final String enemyStampId
    ) {
        final Optional<WorldMapRecord> stored = worldMapRepository.findById(id);
        if (stored.isEmpty()) {
            return 0;
        }
        final WorldMapRecord record = normalize(stored.get());
        final Optional<WorldMapLayerData> objectsLayer = record.getLayers().values().stream()
            .filter(layer -> layer.getType() == WorldMapLayerType.ACTIVE_MAP_OBJECTS)
            .findFirst();
        if (objectsLayer.isEmpty()) {
            return 0;
        }
        final List<Coordinates> cells = new ArrayList<>();
        for (final WorldMapLayerData layer : record.getLayers().values()) {
            cells.addAll(takeOut(tileId, layer.getTileIds(), record.getColumns()));
        }
        if (cells.isEmpty()) {
            return 0;
        }
        final WorldMapLayerData objects = objectsLayer.get();
        if (objects.getEnemyPlacements() == null) {
            objects.setEnemyPlacements(new ArrayList<>());
        }
        for (final Coordinates cell : cells) {
            final EnemyPlacementRecord npc = new EnemyPlacementRecord(
                enemyStampId, cell.x() * TILE_SPRITE_SIZE, cell.y() * TILE_SPRITE_SIZE);
            if (!objects.getEnemyPlacements().contains(npc)) {
                objects.getEnemyPlacements().add(npc);
            }
        }
        worldMapRepository.upsert(record);
        log.info("Put NPC {} in place of tile {} in world map {}: {} cell(s)", enemyStampId, tileId, id, cells.size());
        return cells.size();
    }

    private TileMoveSummary relocateTile(
        final int tileId,
        final WorldMapLayerType target,
        final boolean save
    ) {
        int maps = 0;
        int cells = 0;
        for (final String id : worldMapRepository.findTitlesById().keySet()) {
            final Optional<WorldMapRecord> stored = worldMapRepository.findById(id);
            if (stored.isEmpty()) {
                continue;
            }
            // The normalized copy has a full array per layer, and arrays of its own, so counting changes nothing
            final WorldMapRecord record = normalize(stored.get());
            final int moved = relocateTileIn(record, tileId, target);
            if (moved > 0) {
                maps++;
                cells += moved;
                if (save) {
                    worldMapRepository.upsert(record);
                }
            }
        }
        return new TileMoveSummary(maps, cells);
    }

    private int relocateTileIn(
        final WorldMapRecord record,
        final int tileId,
        final WorldMapLayerType target
    ) {
        final int[] targetIds = record.getLayers().get(target.name()).getTileIds();
        int moved = 0;
        for (final WorldMapLayerData layer : record.getLayers().values()) {
            moved = tryMoveTile(tileId, targetIds, moved, layer.getType() == target, layer.getTileIds());
        }
        return moved;
    }
}
