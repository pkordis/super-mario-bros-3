package house.x1337.app.smb3.repository.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import house.x1337.app.smb3.model.repository.InventoryItemRecord;
import house.x1337.app.smb3.repository.InventoryItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import static com.mongodb.client.model.Filters.eq;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "MONGO_DB")
public class MongoInventoryItemRepository implements InventoryItemRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<InventoryItemRecord> inventoryItemMongoCollection;

    @Override
    public Iterable<InventoryItemRecord> findAll() {
        return inventoryItemMongoCollection.find();
    }

    @Override
    public void upsert(final InventoryItemRecord record) {
        inventoryItemMongoCollection.replaceOne(eq("_id", record.getId()), record, UPSERT);
    }

    @Override
    public void delete(final String id) {
        inventoryItemMongoCollection.deleteOne(eq("_id", id));
    }
}
