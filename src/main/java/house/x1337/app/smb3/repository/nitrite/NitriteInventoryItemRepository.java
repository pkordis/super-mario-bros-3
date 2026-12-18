package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.model.repository.InventoryItemRecord;
import house.x1337.app.smb3.repository.InventoryItemRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteInventoryItemRepository implements InventoryItemRepository {
    private final ObjectRepository<InventoryItemRecord> inventoryItemRecordRepository;

    @Override
    public Iterable<InventoryItemRecord> findAll() {
        return inventoryItemRecordRepository.find();
    }

    @Override
    public void upsert(final InventoryItemRecord record) {
        inventoryItemRecordRepository.update(record, true);
    }

    @Override
    public void delete(final String id) {
        inventoryItemRecordRepository.remove(where("id").eq(id));
    }
}
