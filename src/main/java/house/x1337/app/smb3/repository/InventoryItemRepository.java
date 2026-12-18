package house.x1337.app.smb3.repository;

import house.x1337.app.smb3.model.repository.InventoryItemRecord;

public interface InventoryItemRepository {
    Iterable<InventoryItemRecord> findAll();
    void upsert(InventoryItemRecord record);
    void delete(String id);
}
