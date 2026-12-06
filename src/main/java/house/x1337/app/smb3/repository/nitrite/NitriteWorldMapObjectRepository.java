package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.repository.WorldMapObjectRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteWorldMapObjectRepository implements WorldMapObjectRepository {
    private final ObjectRepository<WorldMapObjectRecord> worldMapObjectRecordRepository;

    @Override
    public void upsert(final WorldMapObjectRecord record) {
        worldMapObjectRecordRepository.update(record, true);
    }

    @Override
    public Iterable<WorldMapObjectRecord> findAll() {
        return worldMapObjectRecordRepository.find();
    }

    @Override
    public Optional<WorldMapObjectRecord> findById(final int id) {
        for (final WorldMapObjectRecord record : worldMapObjectRecordRepository.find(where("id").eq(id))) {
            return Optional.of(record);
        }
        return Optional.empty();
    }
}
