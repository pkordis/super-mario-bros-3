package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.repository.ObjectStampRepository;
import house.x1337.app.smb3.util.converter.ObjectStampConverter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.Comparator.comparing;

/** The object stamps, read once from the repository and kept in a cache the editor and the game read from. */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class ObjectStampService implements ObjectStampConverter {
    private final Map<String, ObjectStamp> cache = new HashMap<>();
    private final ObjectStampRepository objectStampRepository;
    private final TileService tileService;

    @PostConstruct
    public void initCache() {
        objectStampRepository.findAll().forEach(record -> {
            final ObjectStamp stamp = toObjectStamp(record);
            cache.put(stamp.getId(), stamp);
        });
        log.info("Object stamp cache initialised with {} entries.", cache.size());
    }

    public void upsert(final ObjectStamp stamp) {
        objectStampRepository.upsert(toObjectStampRecord(stamp));
        cache.put(stamp.getId(), stamp);
        log.info(
            "Upserted object stamp (id={}, type={}, {}x{} tiles, rendering starter at {}).",
            stamp.getId(),
            stamp.getObjectType(),
            stamp.getColumns(),
            stamp.getRows(),
            stamp.getRenderingStarter()
        );
    }

    public Optional<ObjectStamp> findById(final String id) {
        return Optional.ofNullable(cache.get(id));
    }

    public List<ObjectStamp> findAll() {
        return cache
            .values()
            .stream()
            .sorted(comparing(this::sortKeyOf))
            .toList();
    }

    private String sortKeyOf(final ObjectStamp stamp) {
        final String type = stamp.getObjectType() != null ? stamp.getObjectType().name() : "";
        final String id = stamp.getId() != null ? stamp.getId() : "";
        return type + id;
    }

    @Override
    public TilesProvider getTilesProvider() {
        return tileService;
    }
}
