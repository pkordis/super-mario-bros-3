package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;

import java.util.Optional;

public interface WorldMapObjectRepository {
    Iterable<WorldMapObjectRecord> findAll();
    Optional<WorldMapObjectRecord> findById(int id);
    void upsert(WorldMapObjectRecord record);
}
