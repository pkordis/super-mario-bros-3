package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.model.repository.EnemyRecord;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/** Enemy stamps are found by the context stored with them. */
class NitriteEnemyRepositoryTest {
    private Nitrite nitrite;
    private NitriteEnemyRepository repository;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        repository = new NitriteEnemyRepository(nitrite.getRepository(EnemyRecord.class));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("Each context finds only its own stamps")
    void findsByContext() {
        // Prepare
        repository.upsert(EnemyRecord.builder().id("goomba").enemyType(GOOMBA_NORMAL).context(LEVEL_SCENE).build());
        repository.upsert(EnemyRecord.builder().id("hammer").enemyType(HAMMER_BRO).context(WORLD_MAP).build());

        // Execute & Verify
        assertThat(repository.findByContext(LEVEL_SCENE)).extracting(EnemyRecord::getId).containsExactly("goomba");
        assertThat(repository.findByContext(WORLD_MAP)).extracting(EnemyRecord::getId).containsExactly("hammer");
    }
}