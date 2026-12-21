package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.repository.TileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Updates.combine;
import static com.mongodb.client.model.Updates.set;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoTileRepository implements TileRepository {

    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<TileRecord> tileMongoCollection;

    @Override
    public void insert(final TileRecord record) {
        tileMongoCollection.replaceOne(eq("_id", record.getId()), record, UPSERT);
    }

    @Override
    public Iterable<TileRecord> findAll() {
        return tileMongoCollection.find();
    }

    @Override
    public Optional<TileRecord> findById(final int id) {
        final TileRecord record = tileMongoCollection.find(eq("_id", id)).first();
        return Optional.ofNullable(record);
    }

    @Override
    public void updateMetadata(
        final int id,
        final TileType type,
        final String description,
        final int[] argbData,
        final Integer levelObjectId
    ) {
        tileMongoCollection.updateOne(
            eq("_id", id),
            combine(
                set("type", type != null ? type.name() : null),
                set("description", description),
                set("argbData", argbData),
                set("levelObjectId", levelObjectId)
            )
        );
    }

    @Override
    public void updatePixels(
        final int id,
        final String sha256,
        final int[] originalArgbData,
        final int[] argbData
    ) {
        tileMongoCollection.updateOne(
            eq("_id", id),
            combine(
                set("sha256", sha256),
                set("originalArgbData", originalArgbData),
                set("argbData", argbData)
            )
        );
    }

    @Override
    public void updateReplacedBy(
        final int id,
        final Integer replacedByTileId
    ) {
        tileMongoCollection.updateOne(eq("_id", id), set("replacedByTileId", replacedByTileId));
    }

    @Override
    public void updateReplacedByStamp(
        final int id,
        final String replacedByEnemyStampId,
        final String replacedByObjectStampId
    ) {
        tileMongoCollection.updateOne(eq("_id", id), combine(
            set("replacedByEnemyStampId", replacedByEnemyStampId),
            set("replacedByObjectStampId", replacedByObjectStampId)
        ));
    }

    @Override
    public void delete(final int id) {
        tileMongoCollection.deleteOne(eq("_id", id));
    }
}
