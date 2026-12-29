package house.x1337.app.smb3.service;

import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.EnemyRecord;
import house.x1337.app.smb3.repository.EnemyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A stamp stored without its context gets it on start-up; the stamps of a context come from the context query. */
class EnemyStampServiceTest {
    private final EnemyRepository repository = mock(EnemyRepository.class);
    private final EnemyStampService service = new EnemyStampService(repository, mock(TileService.class));

    @Test
    @DisplayName("Start-up stores the context of the stamps stored without one, and leaves the others")
    void backfillsTheContext() {
        // Prepare
        final EnemyRecord withoutContext = record("hammer").enemyType(HAMMER_BRO).build();
        final EnemyRecord withContext = record("goomba").enemyType(GOOMBA_NORMAL).context(LEVEL_SCENE).build();
        when(repository.findAll()).thenReturn(List.of(withoutContext, withContext));
        final ArgumentCaptor<EnemyRecord> stored = ArgumentCaptor.forClass(EnemyRecord.class);

        // Execute
        service.initCache();

        // Verify
        verify(repository, times(1)).upsert(stored.capture());
        assertThat(stored.getValue().getId()).isEqualTo("hammer");
        assertThat(stored.getValue().getContext()).isEqualTo(WORLD_MAP);
    }

    @Test
    @DisplayName("The stamps of a context are the ones its query finds")
    void findsTheStampsOfAContext() {
        // Prepare
        final EnemyRecord hammer = record("hammer").enemyType(HAMMER_BRO).context(WORLD_MAP).build();
        when(repository.findAll()).thenReturn(List.of(hammer, record("goomba").enemyType(GOOMBA_NORMAL)
            .context(LEVEL_SCENE).build()));
        when(repository.findByContext(WORLD_MAP)).thenReturn(List.of(hammer));
        service.initCache();

        // Execute & Verify
        assertThat(service.findAllIn(WORLD_MAP)).extracting(stamp -> stamp.getId()).containsExactly("hammer");
    }

    private EnemyRecord.EnemyRecordBuilder record(final String id) {
        return EnemyRecord.builder()
            .id(id)
            .rows(1)
            .columns(1)
            .tileIds(new int[] {0})
            .data(new HashMap<>(Map.of(ColorVariant.ATTRIBUTE, 0)));
    }
}
