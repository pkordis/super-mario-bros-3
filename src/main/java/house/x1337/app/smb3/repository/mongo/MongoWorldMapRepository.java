package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.repository.WorldMapRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Projections.include;
import static com.mongodb.client.model.Sorts.descending;
import static java.util.stream.StreamSupport.stream;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoWorldMapRepository implements WorldMapRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<WorldMapRecord> worldMapMongoCollection;

    @Override
    public void upsert(final WorldMapRecord record) {
        worldMapMongoCollection.replaceOne(eq("_id", record.getId()), record, UPSERT);
    }

    @Override
    public Optional<WorldMapRecord> findLastEdited() {
        return Optional.ofNullable(worldMapMongoCollection.find().sort(descending("updatedAt")).limit(1).first());
    }

    @Override
    public List<WorldMapRecord> findPage(
        final int offset,
        final int pageSize
    ) {
        return stream(
            worldMapMongoCollection.find()
                .sort(descending("updatedAt"))
                .skip(offset)
                .limit(pageSize)
                .spliterator(),
            false
        ).toList();
    }

    @Override
    public Optional<WorldMapRecord> findById(final String id) {
        return Optional.ofNullable(worldMapMongoCollection.find(eq("_id", id)).first());
    }

    @Override
    public Map<String, String> findTitlesById() {
        final Map<String, String> titles = new HashMap<>();
        for (final WorldMapRecord record : worldMapMongoCollection.find().projection(include("title"))) {
            titles.put(record.getId(), record.getTitle());
        }
        return titles;
    }

    @Override
    public void delete(final String id) {
        worldMapMongoCollection.deleteOne(eq("_id", id));
    }
}
