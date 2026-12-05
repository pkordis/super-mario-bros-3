package house.x1337.app.smb3.service;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.repository.LevelRecord;
import house.x1337.app.smb3.repository.nitrite.NitriteLevelRepository;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/** Levels round-trip through the service, and saving a map replaces its whole set under the map's id. */
class LevelServiceTest {
    private Nitrite nitrite;
    private LevelService service;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        service = new LevelService(new NitriteLevelRepository(nitrite.getRepository(LevelRecord.class)));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("A saved Level comes back whole for its map, and is gone once deleted")
    void savesAndDeletes() {
        // Prepare
        final Level level = level("world-1", NPC, 0);

        // Execute
        service.save(level);
        final List<Level> stored = service.findByWorldMapId("world-1");
        service.delete(level);

        // Verify
        assertThat(stored).containsExactly(level);
        assertThat(service.findByWorldMapId("world-1")).isEmpty();
    }

    @Test
    @DisplayName("Replacing a map's Levels drops the stored ones and stores the given ones under the map's id")
    void replacesTheSet() {
        // Prepare
        service.save(level("world-1", TILE, 1));
        final Level kept = level(null, TILE, 2);
        service.save(level("world-2", TILE, 1));

        // Execute
        service.replaceAll("world-1", List.of(kept));

        // Verify
        assertThat(kept.getWorldMapId()).isEqualTo("world-1");
        assertThat(service.findByWorldMapId("world-1")).containsExactly(kept);
        assertThat(service.findByWorldMapId("world-2")).hasSize(1);
    }

    private Level level(final String worldMapId, final LevelAnchor anchor, final int number) {
        return Level.builder()
            .worldMapId(worldMapId)
            .anchor(anchor)
            .cell(of(2, 3))
            .number(number)
            .levelSceneId("scene-1")
            .build();
    }
}
