package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import house.x1337.app.smb3.game.object.level.projectile.Boomerang;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.WorldOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_X;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.ROWS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A flying boomerang hurts the player it touches and flies on; a star-invincible player turns it into a puff. */
class BoomerangHitTest {
    private static final float TOLERANCE = 1e-6f;

    private BoomerangBrotherTestWorld world;
    private BoomerangBrother brother;

    @BeforeEach
    void prepare() {
        world = new BoomerangBrotherTestWorld();
        brother = world.brother(0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("Held in the hand it hurts nobody, even a player standing on it")
    void aHeldBoomerangIsHarmless() {
        // Prepare - the player over the hand
        final LevelScenePlayer player = world.playerAt(BROTHER_X + 6, BODY_Y - 23);
        thrown();

        // Execute
        tickProjectiles(14);

        // Verify
        verify(player, never()).getHurtBy(any());
    }

    @Test
    @DisplayName("In flight it hurts the player it touches on alternate ticks, and flies on")
    void itHurtsAndFliesOn() {
        // Prepare
        final LevelScenePlayer player = world.playerAt(BROTHER_X + 6, BODY_Y - 23);
        final Boomerang boomerang = thrown();
        tickProjectiles(15);
        boomerang.setVelocity(boomerang.getVelocity().withX(0).withY(0));
        boomerang.setTurnTimer(100);
        boomerang.setVerticalPhase(1);

        // Execute
        tickProjectiles(10);

        // Verify
        verify(player, times(5)).getHurtBy(boomerang);
        assertThat(boomerang.isExpired()).isFalse();
        assertThat(world.projectileCount()).isOne();
    }

    @Test
    @DisplayName("A star-invincible player turns it into a puff with the kick sound, unhurt and with no score")
    void aStarPlayerPuffsIt() {
        // Prepare
        final LevelScenePlayer player = world.playerAt(BROTHER_X + 6, BODY_Y - 23);
        when(player.isStarInvincible()).thenReturn(true);
        final Boomerang boomerang = thrown();
        tickProjectiles(15);
        boomerang.setVelocity(boomerang.getVelocity().withX(0).withY(0));
        boomerang.setTurnTimer(100);
        boomerang.setVerticalPhase(1);

        // Execute
        tickProjectiles(2);

        // Verify
        verify(player, never()).getHurtBy(any());
        assertThat(boomerang.isExpired()).isTrue();
        assertThat(world.projectileCount()).isZero();
        verify(world.getSoundPlayer()).play(KOOPA_SHELL);
        final ArgumentCaptor<WorldOffset> puff = ArgumentCaptor.forClass(WorldOffset.class);
        verify(world.getPoofMotionManager()).spawnStruckProjectilePuff(eq(world.getGameEngine()), puff.capture());
        assertThat(puff.getValue().x()).isCloseTo((float) (boomerang.getPosition().x() / 16), within(TOLERANCE));
        assertThat(puff.getValue().y())
            .isCloseTo((float) (ROWS - (boomerang.getPosition().y() + 16) / 16), within(TOLERANCE));
        assertThat(player.getRuntimeState().getKillTally()).isZero();
    }

    private Boomerang thrown() {
        final Boomerang boomerang = new Boomerang(world.getGameEngine());
        boomerang.throwFrom(brother, false);
        world.getProjectiles().spawn(boomerang);
        return boomerang;
    }

    private void tickProjectiles(final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            world.getProjectiles().postCollision();
        }
    }
}
