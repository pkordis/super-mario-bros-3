package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.model.repository.PortalRecord;
import house.x1337.app.smb3.repository.PortalRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.model.repository.PortalRecord.Fields.levelSceneId;
import static house.x1337.app.smb3.model.repository.PortalRecord.Fields.linksToId;
import static java.util.stream.StreamSupport.stream;
import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitritePortalRepository implements PortalRepository {
    private final ObjectRepository<PortalRecord> portalObjectRepository;

    @Override
    public List<PortalRecord> findByLevelSceneId(final String id) {
        return stream(
            portalObjectRepository.find(where(levelSceneId).eq(id)).spliterator(),
            false
        ).toList();
    }

    @Override
    public Optional<PortalRecord> findById(final String portalId) {
        return Optional.ofNullable(portalObjectRepository.getById(portalId));
    }

    @Override
    public List<PortalRecord> findAll() {
        return stream(portalObjectRepository.find().spliterator(), false).toList();
    }

    @Override
    public void insertAll(final List<PortalRecord> records) {
        for (final PortalRecord record : records) {
            portalObjectRepository.insert(record);
        }
    }

    @Override
    public void deleteByLevelSceneId(final String id) {
        portalObjectRepository.remove(where(levelSceneId).eq(id));
    }

    @Override
    public void updateLinksToId(final String portalId, final String partnerId) {
        findById(portalId).ifPresent(record -> {
            record.setLinksToId(partnerId);
            portalObjectRepository.update(record);
        });
    }

    @Override
    public void clearLinksTo(final Collection<String> targetIds) {
        if (targetIds == null || targetIds.isEmpty()) {
            return;
        }
        final List<PortalRecord> linked = stream(
            portalObjectRepository.find(where(linksToId).in(targetIds.toArray(String[]::new))).spliterator(),
            false
        ).toList();
        for (final PortalRecord record : linked) {
            record.setLinksToId(null);
            portalObjectRepository.update(record);
        }
    }
}
