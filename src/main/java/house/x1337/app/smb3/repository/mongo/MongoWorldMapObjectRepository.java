package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.repository.WorldMapObjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static com.mongodb.client.model.Filters.eq;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoWorldMapObjectRepository implements WorldMapObjectRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<WorldMapObjectRecord> worldMapObjectMongoCollection;

    @Override
    public void upsert(final WorldMapObjectRecord record) {
        worldMapObjectMongoCollection.replaceOne(eq("_id", record.getId()), record, UPSERT);
    }

    @Override
    public Iterable<WorldMapObjectRecord> findAll() {
        return worldMapObjectMongoCollection.find();
    }

    @Override
    public Optional<WorldMapObjectRecord> findById(final int id) {
        return Optional.ofNullable(worldMapObjectMongoCollection.find(eq("_id", id)).first());
    }
}
