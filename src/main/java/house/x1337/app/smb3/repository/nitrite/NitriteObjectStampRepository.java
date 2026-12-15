package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.model.repository.ObjectStampRecord;
import house.x1337.app.smb3.repository.ObjectStampRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteObjectStampRepository implements ObjectStampRepository {
    private final ObjectRepository<ObjectStampRecord> objectStampObjectRepository;

    @Override
    public void upsert(final ObjectStampRecord record) {
        objectStampObjectRepository.update(record, true);
    }

    @Override
    public Iterable<ObjectStampRecord> findAll() {
        return objectStampObjectRepository.find();
    }

    @Override
    public Optional<ObjectStampRecord> findById(final String id) {
        for (final ObjectStampRecord record : objectStampObjectRepository.find(where("id").eq(id))) {
            return Optional.of(record);
        }
        return Optional.empty();
    }
}
