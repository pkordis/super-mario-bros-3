package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.model.repository.WorldMapRecord;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface WorldMapRepository {
    List<WorldMapRecord> findPage(int offset, int pageSize);
    Map<String, String> findTitlesById();
    Optional<WorldMapRecord> findById(String id);
    Optional<WorldMapRecord> findLastEdited();
    void delete(String id);
    void upsert(WorldMapRecord record);
}
