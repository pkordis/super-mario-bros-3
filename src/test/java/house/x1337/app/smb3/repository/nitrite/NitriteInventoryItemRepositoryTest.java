package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.model.repository.InventoryItemRecord;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/** Inventory item pictures are stored in their own collection, replaced when stored again, and deleted by name. */
class NitriteInventoryItemRepositoryTest {
    private Nitrite nitrite;
    private NitriteInventoryItemRepository repository;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        repository = new NitriteInventoryItemRepository(nitrite.getRepository(InventoryItemRecord.class));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("A picture stored again replaces the first, and a deleted one is gone")
    void storesReplacesAndDeletes() {
        // Prepare
        final int[] first = new int[256];
        final int[] second = new int[256];
        second[0] = 0xFF00FF00;
        repository.upsert(InventoryItemRecord.builder().id("SUPER_MUSHROOM").argbData(first).build());
        repository.upsert(InventoryItemRecord.builder().id("SUPER_MUSHROOM").argbData(second).build());
        repository.upsert(InventoryItemRecord.builder().id("FIRE_FLOWER").argbData(first).build());

        // Execute
        repository.delete("FIRE_FLOWER");

        // Verify
        assertThat(repository.findAll())
            .singleElement()
            .satisfies(record -> {
                assertThat(record.getId()).isEqualTo("SUPER_MUSHROOM");
                assertThat(record.getArgbData()[0]).isEqualTo(0xFF00FF00);
            });
    }
}
