package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.model.repository.LevelRecord;

import java.util.List;

public interface LevelRepository {
    List<LevelRecord> findByWorldMapId(String worldMapId);
    List<LevelRecord> findByWorldMapIdAndType(String worldMapId, LevelType type);
    void delete(String id);
    void deleteByWorldMapId(String worldMapId);
    void upsert(LevelRecord record);
}
