package house.x1337.app.smb3.game.object.level.enemy.base;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** What a player's fireball does to an enemy it reaches. */
class EnemyFireballStrikeTest {
    @Test
    @DisplayName("A hittable enemy is knocked out for 100 points")
    void aHittableEnemyDies() {
        // Prepare
        final EnemyLevelObject enemy = enemy(true);

        // Execute
        enemy.onStruckByFireball(12);

        // Verify
        verify(enemy).knockOutByFireball(12);
        verify(enemy).setPendingScoreReward(SCORE_100);
    }

    @Test
    @DisplayName("An enemy that cannot be hit is left alone")
    void anUnhittableEnemyIsLeftAlone() {
        // Prepare
        final EnemyLevelObject enemy = enemy(false);

        // Execute
        enemy.onStruckByFireball(12);

        // Verify
        verify(enemy, never()).knockOutByFireball(anyInt());
        verify(enemy, never()).setPendingScoreReward(any());
    }

    @Test
    @DisplayName("By default the fireball's death is the kicked shell's")
    void theDefaultDeathIsTheShellKill() {
        // Prepare
        final EnemyLevelObject enemy = enemy(true);
        doCallRealMethod().when(enemy).knockOutByFireball(anyInt());

        // Execute
        enemy.onStruckByFireball(-12);

        // Verify
        verify(enemy).onStruckByKickedObject(-12);
    }

    private EnemyLevelObject enemy(final boolean hittable) {
        final EnemyLevelObject enemy = mock(EnemyLevelObject.class);
        when(enemy.isHittable()).thenReturn(hittable);
        doCallRealMethod().when(enemy).onStruckByFireball(anyInt());
        return enemy;
    }
}
