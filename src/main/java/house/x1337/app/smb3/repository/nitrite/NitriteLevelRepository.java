package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.model.repository.LevelRecord;
import house.x1337.app.smb3.repository.LevelRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;

import static house.x1337.app.smb3.model.repository.LevelRecord.Fields.worldMapId;
import static java.util.stream.StreamSupport.stream;
import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteLevelRepository implements LevelRepository {
    private final ObjectRepository<LevelRecord> worldMapLevelObjectRepository;

    @Override
    public List<LevelRecord> findByWorldMapId(final String id) {
        return stream(worldMapLevelObjectRepository.find(where(worldMapId).eq(id)).spliterator(), false).toList();
    }

    @Override
    public List<LevelRecord> findByWorldMapIdAndType(
        final String id,
        final LevelType type
    ) {
        return findByWorldMapId(id).stream().filter(record -> record.getType() == type).toList();
    }

    @Override
    public void upsert(final LevelRecord record) {
        worldMapLevelObjectRepository.update(record, true);
    }

    @Override
    public void delete(final String id) {
        worldMapLevelObjectRepository.remove(where("id").eq(id));
    }

    @Override
    public void deleteByWorldMapId(final String id) {
        worldMapLevelObjectRepository.remove(where(worldMapId).eq(id));
    }
}
