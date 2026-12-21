package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.model.repository.LevelRecord;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/** Levels are stored in their own collection, found by map and type, deleted by map, and replaced when stored again. */
class NitriteLevelRepositoryTest {
    private Nitrite nitrite;
    private NitriteLevelRepository repository;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        repository = new NitriteLevelRepository(nitrite.getRepository(LevelRecord.class));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("Stored Levels come back with every field, and only for their own map")
    void findsTheLevelsOfAMap() {
        // Prepare
        final LevelRecord first = record("level-1", "world-1", 3);
        final LevelRecord other = record("level-2", "world-2", 1);
        repository.upsert(first);
        repository.upsert(other);

        // Execute & Verify
        assertThat(repository.findByWorldMapId("world-1")).containsExactly(first);
        assertThat(repository.findByWorldMapId("world-2")).containsExactly(other);
    }

    @Test
    @DisplayName("A map's Levels of one type are found apart from its other Levels and from other maps' Levels")
    void findsTheLevelsOfAMapByType() {
        // Prepare
        final LevelRecord fortress = record("fortress", "world-1", 0);
        fortress.setType(FORTRESS);
        final LevelRecord plain = record("plain", "world-1", 1);
        plain.setType(DEFAULT);
        final LevelRecord otherMapFortress = record("other-fortress", "world-2", 0);
        otherMapFortress.setType(FORTRESS);
        repository.upsert(fortress);
        repository.upsert(plain);
        repository.upsert(otherMapFortress);

        // Execute & Verify
        assertThat(repository.findByWorldMapIdAndType("world-1", FORTRESS)).containsExactly(fortress);
        assertThat(repository.findByWorldMapIdAndType("world-1", DEFAULT)).containsExactly(plain);
    }

    @Test
    @DisplayName("Storing a Level again replaces it")
    void upsertReplaces() {
        // Prepare
        repository.upsert(record("level-1", "world-1", 3));
        final LevelRecord changed = record("level-1", "world-1", 7);
        changed.setAnchor(NPC);

        // Execute
        repository.upsert(changed);

        // Verify
        assertThat(repository.findByWorldMapId("world-1")).containsExactly(changed);
    }

    @Test
    @DisplayName("A Level is deleted by id, and a map's Levels all at once")
    void deletes() {
        // Prepare
        repository.upsert(record("level-1", "world-1", 1));
        repository.upsert(record("level-2", "world-1", 2));
        repository.upsert(record("level-3", "world-2", 1));

        // Execute
        repository.delete("level-1");
        final int left = repository.findByWorldMapId("world-1").size();
        repository.deleteByWorldMapId("world-1");

        // Verify
        assertThat(left).isEqualTo(1);
        assertThat(repository.findByWorldMapId("world-1")).isEmpty();
        assertThat(repository.findByWorldMapId("world-2")).hasSize(1);
    }

    private LevelRecord record(final String id, final String worldMapId, final int number) {
        return LevelRecord.builder()
            .id(id)
            .worldMapId(worldMapId)
            .anchor(TILE)
            .cell(of(4, 5))
            .number(number)
            .levelSceneId("scene-1")
            .build();
    }
}
