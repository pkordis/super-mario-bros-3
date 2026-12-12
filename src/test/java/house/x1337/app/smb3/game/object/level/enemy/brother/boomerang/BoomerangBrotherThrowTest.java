package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import house.x1337.app.smb3.game.object.level.projectile.Boomerang;
import house.x1337.app.smb3.game.object.level.projectile.ThrownProjectile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.game.object.level.enemy.brother.base.ThrowingBrotherFamilyEnemy.ARM_RAISED_TICKS;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_X;
import static house.x1337.app.smb3.game.object.level.projectile.BrotherThrownProjectileMotionManager.SLOT_COUNT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The throws: a throw counter that only walking ticks advance, a throw at counts 31 and 95 of every 256, the arm
 * raised for 15 ticks, and six shared slots.
 */
class BoomerangBrotherThrowTest {
    private static final double TOLERANCE = 1e-9;

    private BoomerangBrotherTestWorld world;

    @BeforeEach
    void prepare() {
        world = new BoomerangBrotherTestWorld();
        world.playerAt(BROTHER_X + 64, 0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("Two throws 64 walking ticks apart, then 192 walking ticks of quiet: ticks 33, 113, then 353")
    void throwsInPairs() {
        // Prepare - walking ticks are 2-65, 82-145, 162-225, 242-305, 322-385
        final BoomerangBrother brother = world.brother(0);
        final List<Integer> throwTicks = new ArrayList<>();

        // Execute
        for (int tick = 1; tick <= 400; tick++) {
            world.tick(brother);
            if (brother.getArmRaisedTicks() == ARM_RAISED_TICKS) {
                throwTicks.add(tick);
            }
        }

        // Verify
        assertThat(throwTicks).containsExactly(33, 113, 353);
    }

    @Test
    @DisplayName("A throw puts a boomerang in his hand, aimed at the player")
    void aThrowPutsABoomerangInHisHand() {
        // Prepare
        final BoomerangBrother brother = world.brother(0);

        // Execute
        world.tick(brother, 33);

        // Verify
        final Boomerang boomerang = world.boomerang().orElseThrow();
        assertThat(boomerang.isHeld()).isTrue();
        assertThat(boomerang.getThrower()).isSameAs(brother);
        assertThat(boomerang.getVelocity().x()).isEqualTo(32);
        assertThat(boomerang.getPosition().x()).isCloseTo(brother.getPosition().x() - 8, within(TOLERANCE));
        assertThat(boomerang.getPosition().y()).isCloseTo(BODY_Y - 16 + 3, within(TOLERANCE));
    }

    @Test
    @DisplayName("The arm stays up for 15 ticks from the throw")
    void theArmStaysUpForFifteenTicks() {
        // Prepare
        final BoomerangBrother brother = world.brother(0);
        world.tick(brother, 33);

        // Execute & Verify
        world.tick(brother, 14);
        assertThat(brother.isArmRaised()).isTrue();
        world.tick(brother, 1);
        assertThat(brother.isArmRaised()).isFalse();
    }

    @Test
    @DisplayName("With the six slots taken the arm still goes up, but no boomerang comes")
    void noRoomNoBoomerang() {
        // Prepare
        final BoomerangBrother brother = world.brother(0);
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            world.getProjectiles().spawn(stillProjectile());
        }

        // Execute
        world.tick(brother, 33);

        // Verify
        assertThat(brother.isArmRaised()).isTrue();
        assertThat(world.boomerang()).isEmpty();
        assertThat(world.projectileCount()).isEqualTo(SLOT_COUNT);
    }

    @Test
    @DisplayName("A brother partly off the screen raises his arm but throws nothing")
    void offTheScreenNoBoomerang() {
        // Prepare - his right column past the screen's right edge
        world.viewAt(BROTHER_X - 250, 0);
        final BoomerangBrother brother = world.brother(0);

        // Execute
        world.tick(brother, 33);

        // Verify
        assertThat(brother.isArmRaised()).isTrue();
        assertThat(world.boomerang()).isEmpty();
    }

    @Test
    @DisplayName("Thrown at a player on his left, the boomerang goes left")
    void aPlayerOnTheLeft() {
        // Prepare
        world.playerAt(BROTHER_X - 64, 0);
        final BoomerangBrother brother = world.brother(0);

        // Execute
        world.tick(brother, 33);

        // Verify
        final Boomerang boomerang = world.boomerang().orElseThrow();
        assertThat(boomerang.getVelocity().x()).isEqualTo(-32);
        assertThat(boomerang.getPosition().x()).isCloseTo(brother.getPosition().x() + 8, within(TOLERANCE));
    }

    private ThrownProjectile stillProjectile() {
        final ThrownProjectile projectile = mock(ThrownProjectile.class);
        when(projectile.getGameEngine()).thenReturn(world.getGameEngine());
        return projectile;
    }
}
