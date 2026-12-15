package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import house.x1337.app.smb3.model.repository.ObjectStampRecord;
import house.x1337.app.smb3.repository.ObjectStampRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static com.mongodb.client.model.Filters.eq;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoObjectStampRepository implements ObjectStampRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<ObjectStampRecord> objectStampMongoCollection;

    @Override
    public void upsert(final ObjectStampRecord record) {
        objectStampMongoCollection.replaceOne(eq("_id", record.getId()), record, UPSERT);
    }

    @Override
    public Iterable<ObjectStampRecord> findAll() {
        return objectStampMongoCollection.find();
    }

    @Override
    public Optional<ObjectStampRecord> findById(final String id) {
        return Optional.ofNullable(objectStampMongoCollection.find(eq("_id", id)).first());
    }
}
