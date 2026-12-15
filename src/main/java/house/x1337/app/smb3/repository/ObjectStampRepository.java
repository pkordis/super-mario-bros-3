package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.model.repository.ObjectStampRecord;

import java.util.Optional;

public interface ObjectStampRepository {
    void upsert(ObjectStampRecord record);
    Iterable<ObjectStampRecord> findAll();
    Optional<ObjectStampRecord> findById(String id);
}
