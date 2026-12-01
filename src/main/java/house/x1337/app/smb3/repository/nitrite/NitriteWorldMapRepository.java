package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.repository.WorldMapRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.repository.Cursor;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.stream.StreamSupport.stream;
import static org.dizitart.no2.collection.FindOptions.orderBy;
import static org.dizitart.no2.common.SortOrder.Descending;
import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteWorldMapRepository implements WorldMapRepository {
    private final ObjectRepository<WorldMapRecord> worldMapObjectRepository;

    @Override
    public void upsert(final WorldMapRecord record) {
        worldMapObjectRepository.update(record, true);
    }

    @Override
    public Optional<WorldMapRecord> findLastEdited() {
        final Cursor<WorldMapRecord> cursor = worldMapObjectRepository.find(
            orderBy("updatedAt", Descending).limit(1L)
        );
        for (final WorldMapRecord record : cursor) {
            return Optional.of(record);
        }
        return Optional.empty();
    }

    @Override
    public List<WorldMapRecord> findPage(
        final int offset,
        final int pageSize
    ) {
        final Cursor<WorldMapRecord> cursor = worldMapObjectRepository.find(
            orderBy("updatedAt", Descending).skip(offset).limit(pageSize)
        );
        return stream(cursor.spliterator(), false).toList();
    }

    @Override
    public Optional<WorldMapRecord> findById(final String id) {
        return Optional.ofNullable(worldMapObjectRepository.getById(id));
    }

    /**
     * Nitrite cannot project an object repository, so this reads every map whole.
     */
    @Override
    public Map<String, String> findTitlesById() {
        final Map<String, String> titles = new HashMap<>();
        for (final WorldMapRecord record : worldMapObjectRepository.find()) {
            titles.put(record.getId(), record.getTitle());
        }
        return titles;
    }

    @Override
    public void delete(final String id) {
        worldMapObjectRepository.remove(where("id").eq(id));
    }
}
