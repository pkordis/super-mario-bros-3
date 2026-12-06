package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.WorldMapObjectRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.Comparator.comparing;

/**
 * The world map objects, cached. A world map tile stands for the record its link names, or else for the record with
 * its own id; for a world map tile the link is held in {@link Tile#getLevelObjectId()}.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class WorldMapObjectService {
    private final Map<Integer, WorldMapObjectRecord> cache = new HashMap<>();
    private final WorldMapObjectRepository worldMapObjectRepository;

    @PostConstruct
    public void initCache() {
        worldMapObjectRepository.findAll().forEach(record -> cache.put(record.getId(), record));
        log.info("World map object cache initialised with {} entries.", cache.size());
    }

    public Optional<WorldMapObjectRecord> findByTile(final Tile tile) {
        final Integer linkedId = tile.getLevelObjectId();
        final WorldMapObjectRecord linked = linkedId == null ? null : cache.get(linkedId);
        return Optional.ofNullable(linked != null ? linked : cache.get(tile.getId()));
    }

    /** @return the record of every tile that has one, by tile id */
    public Map<Integer, WorldMapObjectRecord> findAllByTiles(final Collection<Tile> tiles) {
        final Map<Integer, WorldMapObjectRecord> result = new HashMap<>();
        for (final Tile tile : tiles) {
            findByTile(tile).ifPresent(record -> result.put(tile.getId(), record));
        }
        return result;
    }

    /** @return the records whose type still exists, by type label and then id */
    public List<WorldMapObjectRecord> getWorldMapObjects() {
        return cache
            .values()
            .stream()
            .filter(record -> record.findWorldMapObjectType().isPresent())
            .sorted(comparing((WorldMapObjectRecord record) -> record.findWorldMapObjectType()
                    .map(WorldMapObjectTypeSingleTiled::getLabel)
                    .orElseThrow())
                .thenComparing(WorldMapObjectRecord::getId))
            .toList();
    }

    public void upsert(final WorldMapObjectRecord record) {
        worldMapObjectRepository.upsert(record);
        cache.put(record.getId(), record);
        log.debug("Upserted world map object (id={}, type={}).", record.getId(), record.getType());
    }
}
