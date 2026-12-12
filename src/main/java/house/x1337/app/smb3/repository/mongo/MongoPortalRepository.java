package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import house.x1337.app.smb3.model.repository.PortalRecord;
import house.x1337.app.smb3.repository.PortalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.in;
import static com.mongodb.client.model.Updates.set;
import static house.x1337.app.smb3.model.repository.PortalRecord.Fields.levelSceneId;
import static house.x1337.app.smb3.model.repository.PortalRecord.Fields.linksToId;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoPortalRepository implements PortalRepository {
    private final MongoCollection<PortalRecord> portalMongoCollection;

    @Override
    public List<PortalRecord> findByLevelSceneId(final String id) {
        return portalMongoCollection.find(eq(levelSceneId, id)).into(new ArrayList<>());
    }

    @Override
    public Optional<PortalRecord> findById(final String id) {
        return Optional.ofNullable(portalMongoCollection.find(eq("_id", id)).first());
    }

    @Override
    public List<PortalRecord> findAll() {
        return portalMongoCollection.find().into(new ArrayList<>());
    }

    @Override
    public void insertAll(final List<PortalRecord> records) {
        // insertMany rejects an empty list.
        if (records.isEmpty()) {
            return;
        }
        portalMongoCollection.insertMany(records);
    }

    @Override
    public void deleteByLevelSceneId(final String id) {
        portalMongoCollection.deleteMany(eq(levelSceneId, id));
    }

    @Override
    public void updateLinksToId(final String id, final String partnerId) {
        portalMongoCollection.updateOne(eq("_id", id), set(linksToId, partnerId));
    }

    @Override
    public void clearLinksTo(final Collection<String> targetIds) {
        if (targetIds == null || targetIds.isEmpty()) {
            return;
        }
        portalMongoCollection.updateMany(in(linksToId, targetIds), set(linksToId, null));
    }
}
