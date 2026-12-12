package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.model.repository.PortalRecord;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PortalRepository {
    List<PortalRecord> findAll();
    List<PortalRecord> findByLevelSceneId(String levelSceneId);
    Optional<PortalRecord> findById(String id);
    void clearLinksTo(Collection<String> targetIds);
    void deleteByLevelSceneId(String levelSceneId);
    void insertAll(List<PortalRecord> records);
    void updateLinksToId(String id, String linksToId);
}
