package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/** Map objects are stored in their own collection, found by id, and replaced when stored again. */
class NitriteWorldMapObjectRepositoryTest {
    private Nitrite nitrite;
    private NitriteWorldMapObjectRepository repository;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        repository = new NitriteWorldMapObjectRepository(nitrite.getRepository(WorldMapObjectRecord.class));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("A stored map object comes back with every field")
    void findsTheMapObject() {
        // Prepare
        final Map<String, Object> data = new HashMap<>();
        data.put("speed", "fast");
        final WorldMapObjectRecord record = WorldMapObjectRecord.builder()
            .id(7)
            .type(DANCING_BUSH.name())
            .description("Near the start")
            .data(data)
            .build();

        // Execute
        repository.upsert(record);

        // Verify
        assertThat(repository.findById(7)).contains(record);
        assertThat(repository.findById(8)).isEmpty();
        assertThat(repository.findAll()).containsExactly(record);
        assertThat(record.findWorldMapObjectType()).contains(DANCING_BUSH);
    }

    @Test
    @DisplayName("Storing a map object again replaces it")
    void upsertReplaces() {
        // Prepare
        repository.upsert(WorldMapObjectRecord.builder().id(7).type(DANCING_BUSH.name()).build());
        final WorldMapObjectRecord changed = WorldMapObjectRecord.builder()
            .id(7)
            .type(DANCING_BUSH.name())
            .description("Moved")
            .build();

        // Execute
        repository.upsert(changed);

        // Verify
        assertThat(repository.findAll()).containsExactly(changed);
    }
}
