package house.x1337.app.smb3.game.object.level.enemy.podoboo;

import house.x1337.app.smb3.enumeration.enemy.PodobooDirection;
import house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.enemy.PodobooDirection.DIRECTION_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.PodobooDirection.HIGH_TO_LOW;
import static house.x1337.app.smb3.enumeration.enemy.PodobooDirection.LOW_TO_HIGH;
import static house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld.LAVA_ROW;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class PodobooTest {
    private static final int COLUMN = 5;
    private static final int LAVA_TOP = LAVA_ROW * TILE_SPRITE_SIZE;
    private static final int MAX_TICKS = 1000;

    private final FortressEnemyTestWorld world = new FortressEnemyTestWorld();

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("One from the lava starts half a tile right of its cell, one from the ceiling on its cell")
    void itStartsHalfATileRightOfItsCellFromTheLava() {
        // Execute
        final Podoboo fromTheLava = podoboo(LAVA_ROW - 4, LOW_TO_HIGH);
        final Podoboo fromTheCeiling = podoboo(5, HIGH_TO_LOW);

        // Verify
        assertThat(fromTheLava.getPosition().x()).isEqualTo(COLUMN * TILE_SPRITE_SIZE + 8.0);
        assertThat(fromTheLava.getPosition().y()).isEqualTo((LAVA_ROW - 4) * TILE_SPRITE_SIZE * 1.0);
        assertThat(fromTheCeiling.getPosition().x()).isEqualTo(COLUMN * TILE_SPRITE_SIZE * 1.0);
    }

    @Test
    @DisplayName("It falls from where it is placed into the lava, and hides in it set to leap by how far it fell")
    void itFallsIntoTheLava() {
        // Prepare
        final Podoboo podoboo = podoboo(LAVA_ROW - 4, LOW_TO_HIGH);

        // Execute
        final boolean fellShowingTheFallingPicture = podoboo.isShownFalling();
        tickUntilOutOfSight(podoboo);

        // Verify
        assertThat(fellShowingTheFallingPicture).isTrue();
        assertThat(podoboo.getPosition().y()).isBetween(LAVA_TOP - 16.0, LAVA_TOP - 1.0);
        assertThat(podoboo.getVelocity().y()).as("Three tiles down: 3.5 px a tick up").isEqualTo(-56);
        assertThat(podoboo.isHittable()).as("Nothing touches it in the lava").isFalse();
        verify(world.getSplashes())
            .splashAt(world.getGameEngine(), podoboo.getPosition().x(), podoboo.getPosition().y() - 4);
    }

    @Test
    @DisplayName("It stays in the lava for 64 ticks or more, then leaps back to about the height it was placed at")
    void itLeapsBackUp() {
        // Prepare
        final Podoboo podoboo = podoboo(LAVA_ROW - 6, LOW_TO_HIGH);
        final double placedAt = podoboo.getPosition().y();
        tickUntilOutOfSight(podoboo);

        // Execute
        int hiddenTicks = 0;
        while (podoboo.isOutOfSight()) {
            tick(podoboo);
            hiddenTicks++;
        }
        final boolean leapsShowingTheRisingPicture = !podoboo.isShownFalling();
        double highest = podoboo.getPosition().y();
        while (podoboo.getVelocity().rising()) {
            tick(podoboo);
            highest = Math.min(highest, podoboo.getPosition().y());
        }

        // Verify
        assertThat(hiddenTicks).isEqualTo(Podoboo.HIDE_TICKS_BASE);
        verify(world.getSplashes(), times(2)).splashAt(eq(world.getGameEngine()), anyDouble(), anyDouble());
        assertThat(leapsShowingTheRisingPicture).isTrue();
        assertThat(highest).isCloseTo(placedAt, within((double) TILE_SPRITE_SIZE));
    }

    @Test
    @DisplayName("One from the ceiling hides where it is placed, then drops about 123 px and climbs back to hide again")
    void itDropsFromTheCeiling() {
        // Prepare
        final Podoboo podoboo = podoboo(5, HIGH_TO_LOW);
        final double placedAt = podoboo.getPosition().y();
        tickUntilOutOfSight(podoboo);
        while (podoboo.isOutOfSight()) {
            tick(podoboo);
        }

        // Execute
        double lowest = podoboo.getPosition().y();
        int ticks = 0;
        while (!podoboo.isOutOfSight() && ticks < MAX_TICKS) {
            tick(podoboo);
            lowest = Math.max(lowest, podoboo.getPosition().y());
            ticks++;
        }

        // Verify
        assertThat(lowest - placedAt).isCloseTo(123, within(4.0));
        assertThat(podoboo.isOutOfSight()).as("Back by the ceiling").isTrue();
        assertThat(podoboo.getPosition().y()).isLessThan(placedAt);
        verify(world.getSplashes(), never()).splashAt(any(), anyDouble(), anyDouble());
    }

    @Test
    @DisplayName("It cannot be stomped, burnt or tail-whipped, and it hurts whoever touches it")
    void itHurtsAndShrugsOffMostAttacks() {
        // Prepare
        final Podoboo podoboo = podoboo(LAVA_ROW - 4, LOW_TO_HIGH);
        final LevelScenePlayer player = world.playerAt(0, 0);

        // Execute
        podoboo.onTailAttack(player);
        podoboo.onCollisionFromAbove(player);
        podoboo.onPlayerOverlap(player);

        // Verify
        assertThat(podoboo.canBeStomped()).isFalse();
        assertThat(podoboo.isFireImmune()).isTrue();
        assertThat(podoboo.isDefeated()).isFalse();
        verify(player, times(2)).getHurtBy(podoboo);
    }

    @Test
    @DisplayName("A shell, or a star-invincible player, knocks it out; in the lava nothing reaches it")
    void aShellKnocksItOut() {
        // Prepare
        final Podoboo inTheAir = podoboo(LAVA_ROW - 4, LOW_TO_HIGH);
        final Podoboo inTheLava = podoboo(LAVA_ROW - 4, LOW_TO_HIGH);
        tickUntilOutOfSight(inTheLava);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);

        // Execute
        inTheAir.onStruckByKickedObject(16);
        inTheLava.onStruckByKickedObject(16);
        inTheLava.onPlayerOverlap(player);

        // Verify
        assertThat(inTheAir.isDefeated()).isTrue();
        assertThat(inTheAir.isKilledByRammedObject()).isTrue();
        assertThat(inTheLava.isDefeated()).isFalse();
        verify(player, never()).getHurtBy(inTheLava);
    }

    private Podoboo podoboo(final int row, final PodobooDirection direction) {
        final Podoboo podoboo = new Podoboo(world.getGameEngine(), of(COLUMN, row));
        podoboo.setRandom(() -> 0L);
        podoboo.init();
        podoboo.configure(new LevelObjectData(Map.of(DIRECTION_ATTRIBUTE, direction.name())));
        podoboo.spawnIntoScene();
        return podoboo;
    }

    private void tick(final Podoboo podoboo) {
        world.getLevelFrameCounter().tick();
        podoboo.motionUpdate();
    }

    private void tickUntilOutOfSight(final Podoboo podoboo) {
        for (int tick = 0; tick < MAX_TICKS && !podoboo.isOutOfSight(); tick++) {
            tick(podoboo);
        }
        assertThat(podoboo.isOutOfSight()).as("Gone out of sight").isTrue();
    }
}
