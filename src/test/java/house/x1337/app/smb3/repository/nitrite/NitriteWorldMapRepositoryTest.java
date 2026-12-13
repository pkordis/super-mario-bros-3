package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.MusicTrack.WORLD_1_GRASS_LAND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/** Runs the Nitrite world map repository against an in-memory database with the production Jackson mapper. */
class NitriteWorldMapRepositoryTest {
    private static final EnemyPlacementRecord HAMMER_BRO = new EnemyPlacementRecord("hammer-bro", 48, 16);

    private Nitrite nitrite;
    private NitriteWorldMapRepository repository;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        repository = new NitriteWorldMapRepository(nitrite.getRepository(WorldMapRecord.class));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("A map is stored whole and read back: size, number, title, description, music, layers and placements")
    void aMapIsReadBackWhole() {
        // Prepare
        final WorldMapRecord stored = map("world-1", "World 1", 10L);
        stored.setNumber(1);
        stored.setDescription("Grass Land");
        stored.setBackgroundMusic(WORLD_1_GRASS_LAND);
        stored.setLayers(Map.of(
            BACKGROUND.name(),
            layer(BACKGROUND, List.of(), 1001, 1001, 1002, 1001, 1001, 1001),
            ACTIVE_MAP_OBJECTS.name(),
            layer(ACTIVE_MAP_OBJECTS, List.of(HAMMER_BRO), 0, 0, 0, 0, 0, 0)
        ));
        repository.upsert(stored);

        // Execute
        final WorldMapRecord read = repository.findById("world-1").orElseThrow();

        // Verify
        assertThat(read.getRows()).isEqualTo(2);
        assertThat(read.getColumns()).isEqualTo(3);
        assertThat(read.getNumber()).isEqualTo(1);
        assertThat(read.getTitle()).isEqualTo("World 1");
        assertThat(read.getDescription()).isEqualTo("Grass Land");
        assertThat(read.getBackgroundMusic()).isEqualTo(WORLD_1_GRASS_LAND);
        assertThat(read.getUpdatedAt()).isEqualTo(10L);
        assertThat(read.getLayers().get(BACKGROUND.name()).getType()).isEqualTo(BACKGROUND);
        assertThat(read.getLayers().get(BACKGROUND.name()).getTileIds())
            .containsExactly(1001, 1001, 1002, 1001, 1001, 1001);
        assertThat(read.getLayers().get(ACTIVE_MAP_OBJECTS.name()).getEnemyPlacements())
            .containsExactly(HAMMER_BRO);
    }

    @Test
    @DisplayName("Saving a map again replaces it")
    void savingAgainReplaces() {
        // Prepare
        repository.upsert(map("world-1", "World 1", 10L));

        // Execute
        repository.upsert(map("world-1", "World 1 (edited)", 20L));

        // Verify
        assertThat(repository.findTitlesById()).containsOnly(Map.entry("world-1", "World 1 (edited)"));
    }

    @Test
    @DisplayName("The last edited map is the one with the latest update, and a page lists the newest first")
    void theNewestComesFirst() {
        // Prepare
        repository.upsert(map("world-1", "World 1", 10L));
        repository.upsert(map("world-3", "World 3", 30L));
        repository.upsert(map("world-2", "World 2", 20L));

        // Execute
        final WorldMapRecord lastEdited = repository.findLastEdited().orElseThrow();
        final List<WorldMapRecord> page = repository.findPage(1, 2);

        // Verify
        assertThat(lastEdited.getId()).isEqualTo("world-3");
        assertThat(page).extracting(WorldMapRecord::getId).containsExactly("world-2", "world-1");
    }

    @Test
    @DisplayName("With no map stored there is no last edited map")
    void noMapNoLastEdited() {
        // Execute & Verify
        assertThat(repository.findLastEdited()).isEmpty();
    }

    @Test
    @DisplayName("A deleted map is gone, and an unknown id finds nothing")
    void aDeletedMapIsGone() {
        // Prepare
        repository.upsert(map("world-1", "World 1", 10L));
        repository.upsert(map("world-2", "World 2", 20L));

        // Execute
        repository.delete("world-1");

        // Verify
        assertThat(repository.findById("world-1")).isEmpty();
        assertThat(repository.findTitlesById()).containsOnlyKeys("world-2");
    }

    private WorldMapRecord map(final String id, final String title, final long updatedAt) {
        return WorldMapRecord.builder()
            .id(id)
            .title(title)
            .rows(2)
            .columns(3)
            .updatedAt(updatedAt)
            .build();
    }

    private WorldMapLayerData layer(
        final WorldMapLayerType type,
        final List<EnemyPlacementRecord> placements,
        final int... tileIds
    ) {
        return WorldMapLayerData.builder().type(type).tileIds(tileIds).enemyPlacements(placements).build();
    }
}
