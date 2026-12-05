package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.model.repository.LevelRecord;

import java.util.List;

public interface LevelRepository {
    List<LevelRecord> findByWorldMapId(String worldMapId);
    void delete(String id);
    void deleteByWorldMapId(String worldMapId);
    void upsert(LevelRecord record);
}
