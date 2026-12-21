package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.model.repository.LevelRecord;
import house.x1337.app.smb3.repository.LevelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static house.x1337.app.smb3.model.repository.LevelRecord.Fields.type;
import static house.x1337.app.smb3.model.repository.LevelRecord.Fields.worldMapId;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoLevelRepository implements LevelRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<LevelRecord> worldMapLevelMongoCollection;

    @Override
    public List<LevelRecord> findByWorldMapId(final String id) {
        return worldMapLevelMongoCollection.find(eq(worldMapId, id)).into(new ArrayList<>());
    }

    @Override
    public List<LevelRecord> findByWorldMapIdAndType(
        final String id,
        final LevelType levelType
    ) {
        return worldMapLevelMongoCollection.find(and(eq(worldMapId, id), eq(type, levelType.name())))
            .into(new ArrayList<>());
    }

    @Override
    public void upsert(final LevelRecord record) {
        worldMapLevelMongoCollection.replaceOne(eq("_id", record.getId()), record, UPSERT);
    }

    @Override
    public void delete(final String id) {
        worldMapLevelMongoCollection.deleteOne(eq("_id", id));
    }

    @Override
    public void deleteByWorldMapId(final String id) {
        worldMapLevelMongoCollection.deleteMany(eq(worldMapId, id));
    }
}
