package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.object.level.projectile.Boomerang;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.SoundChannelRule.PLAYS_THROUGH;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_X;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * The boomerang's own flight, ticked by its manager alone so the thrower stands still. Offsets are from the hand of a
 * thrower facing right, 8 px left of him and 3 px below the top of his figure.
 */
class BoomerangFlightTest {
    private static final double TOLERANCE = 1e-9;
    private static final double HAND_X = BROTHER_X - 8;
    private static final double HAND_Y = BODY_Y - 16 + 3;

    private BoomerangBrotherTestWorld world;
    private BoomerangBrother brother;

    @BeforeEach
    void prepare() {
        world = new BoomerangBrotherTestWorld();
        world.viewAt(32, 0);
        world.playerAt(BROTHER_X + 200, 0);
        brother = world.brother(0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("It stays in the hand for 15 ticks, then flies out at 2 px a tick and climbs")
    void itLeavesTheHandAfterFifteenTicks() {
        // Prepare
        final Boomerang boomerang = thrown(true);

        // Execute
        final List<PixelPosition> path = fly(boomerang, 16);

        // Verify
        assertThat(boomerang.getHoldTicks()).isZero();
        assertOffset(path, 14, 0, 0);
        assertOffset(path, 15, 0, 0);
        assertOffset(path, 16, 2, -1.3125);
    }

    @Test
    @DisplayName("The tick-exact path: out at full speed, a 127 px turn, a 28.875 px climb, back level 11.625 px low")
    void theTickExactPath() {
        // Prepare
        final Boomerang boomerang = thrown(true);

        // Execute
        final List<PixelPosition> path = fly(boomerang, 166);

        // Verify
        assertOffset(path, 57, 84, -28.875);
        assertOffset(path, 63, 96, -28.5);
        assertOffset(path, 94, 127, -8.625);
        assertOffset(path, 95, 127, -7.5);
        assertOffset(path, 127, 94, 11.5);
        assertOffset(path, 130, 88, 11.625);
        assertOffset(path, 166, 16, 11.625);
        assertThat(path.stream().mapToDouble(PixelPosition::x).max().orElseThrow() - HAND_X)
            .isCloseTo(127, within(TOLERANCE));
        assertThat(path.stream().mapToDouble(PixelPosition::y).min().orElseThrow() - HAND_Y)
            .isCloseTo(-28.875, within(TOLERANCE));
    }

    @Test
    @DisplayName("The X speed holds at 32 for 63 ticks, then swings by 1 a tick to -32 and stays there")
    void theHorizontalSwing() {
        // Prepare
        final Boomerang boomerang = thrown(true);
        final List<FixedPointVelocity> velocities = new ArrayList<>();

        // Execute
        for (int advance = 1; advance <= 166; advance++) {
            world.getProjectiles().postCollision();
            velocities.add(boomerang.getVelocity());
        }

        // Verify
        assertThat(velocities.get(62).x()).isEqualTo(32);
        assertThat(velocities.get(63).x()).isEqualTo(31);
        assertThat(velocities.get(126).x()).isEqualTo(-32);
        assertThat(velocities.subList(126, 166)).allMatch(velocity -> velocity.x() == -32);
        assertThat(velocities.get(125).x()).isEqualTo(-31);
    }

    @Test
    @DisplayName("It is sent back for good on the swing that ends after it started sinking")
    void itReturnsForGood() {
        // Prepare
        final Boomerang boomerang = thrown(true);

        // Execute & Verify
        fly(boomerang, 126);
        assertThat(boomerang.isReturning()).isFalse();
        fly(boomerang, 1);
        assertThat(boomerang.isReturning()).isTrue();
        assertThat(boomerang.getVerticalPhase()).isEqualTo(1);
    }

    @Test
    @DisplayName("The Y speed sinks from -22 by 1 every other tick to 18, then eases back to 0 and stays level")
    void theVerticalSwing() {
        // Prepare
        final Boomerang boomerang = thrown(true);
        final List<Integer> ySpeeds = new ArrayList<>();

        // Execute
        for (int advance = 1; advance <= 166; advance++) {
            world.getProjectiles().postCollision();
            ySpeeds.add(boomerang.getVelocity().y());
        }

        // Verify
        assertThat(ySpeeds.subList(0, 15)).as("In the hand").containsOnly(-22);
        assertThat(ySpeeds.stream().mapToInt(Integer::intValue).max().orElseThrow()).isEqualTo(18);
        assertThat(ySpeeds.stream().mapToInt(Integer::intValue).min().orElseThrow()).isEqualTo(-22);
        assertThat(ySpeeds.subList(129, 166)).containsOnly(0);
    }

    @Test
    @DisplayName("Thrown left, the flight is the mirror image")
    void thrownLeftIsTheMirrorImage() {
        // Prepare
        world.viewAt(-100, 0);
        world.playerAt(0, 0);
        brother.faceClosestPlayer();
        final Boomerang boomerang = thrown(false);
        final double handX = BROTHER_X + 8;

        // Execute
        final List<PixelPosition> path = fly(boomerang, 95);

        // Verify
        assertThat(path.get(94).x() - handX).isCloseTo(-127, within(TOLERANCE));
        assertThat(path.get(94).y() - HAND_Y).isCloseTo(-7.5, within(TOLERANCE));
    }

    @Test
    @DisplayName("It asks for its sound on every tick in flight, none while held, and the sound plays through")
    void itSoundsInFlight() {
        // Prepare
        final Boomerang boomerang = thrown(true);

        // Execute & Verify
        fly(boomerang, 15);
        verify(world.getSoundPlayer(), never()).play(SoundEffect.BOOMERANG);
        fly(boomerang, 10);
        verify(world.getSoundPlayer(), times(10)).play(SoundEffect.BOOMERANG);
        assertThat(SoundEffect.BOOMERANG.getChannelRule()).isEqualTo(PLAYS_THROUGH);
    }

    @Test
    @DisplayName("Its thrower catches it on the way back: it is gone on the tick it is 14 px past his hand")
    void itsThrowerCatchesIt() {
        // Prepare
        final Boomerang boomerang = thrown(true);

        // Execute
        fly(boomerang, 166);
        final boolean beforeTheCatch = boomerang.isExpired();
        world.getProjectiles().postCollision();

        // Verify
        assertThat(beforeTheCatch).isFalse();
        assertThat(boomerang.isExpired()).isTrue();
        assertThat(world.projectileCount()).isZero();
    }

    @Test
    @DisplayName("With its thrower gone it flies on past him and leaves the screen")
    void withoutItsThrowerItFliesOn() {
        // Prepare
        final Boomerang boomerang = thrown(true);
        fly(boomerang, 100);
        brother.setExpired(true);

        // Execute
        fly(boomerang, 80);

        // Verify
        assertThat(boomerang.getPosition().x()).isLessThan(BROTHER_X - 8);
        assertThat(world.projectileCount()).isOne();

        // Execute & Verify - it leaves the screen's left edge
        fly(boomerang, 60);
        assertThat(world.projectileCount()).isZero();
    }

    @Test
    @DisplayName("A thrower who turns round while holding it throws it his new way")
    void itTurnsWithItsThrower() {
        // Prepare
        final Boomerang boomerang = thrown(true);
        fly(boomerang, 5);

        // Execute
        brother.setFacingRight(false);
        fly(boomerang, 1);

        // Verify
        assertThat(boomerang.getVelocity().x()).isEqualTo(-32);
        assertThat(boomerang.getPosition().x()).isCloseTo(BROTHER_X + 8, within(TOLERANCE));
        assertThat(boomerang.getTurnCount()).as("Its swing now slows a leftward flight").isEqualTo(2);
    }

    @Test
    @DisplayName("A thrower beaten while holding it drops it for good")
    void aBeatenThrowerDropsIt() {
        // Prepare
        final Boomerang boomerang = thrown(true);
        fly(boomerang, 5);

        // Execute
        brother.onStruckByKickedObject(8);
        fly(boomerang, 1);

        // Verify
        assertThat(boomerang.isExpired()).isTrue();
        assertThat(world.projectileCount()).isZero();
    }

    @Test
    @DisplayName("It spins through 4 frames of 4 ticks, the first two the others turned half round")
    void itSpins() {
        // Prepare
        final Boomerang boomerang = thrown(true);
        fly(boomerang, 15);

        // Execute & Verify
        final List<Integer> frames = new ArrayList<>();
        final List<Boolean> rotations = new ArrayList<>();
        for (int advance = 0; advance < 16; advance++) {
            fly(boomerang, 1);
            frames.add(boomerang.frameIndex());
            rotations.add(boomerang.isRotated());
        }
        assertThat(frames).containsExactly(0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 0);
        assertThat(rotations.get(4)).isTrue();
        assertThat(rotations.get(8)).isFalse();
        assertThat(boomerang.isFlippedHorizontally()).as("Turned half round and mirrored for the right").isFalse();
        assertThat(boomerang.isFlippedVertically()).isTrue();
    }

    private Boomerang thrown(final boolean towardsTheRight) {
        final Boomerang boomerang = new Boomerang(world.getGameEngine());
        boomerang.throwFrom(brother, towardsTheRight);
        world.getProjectiles().spawn(boomerang);
        return boomerang;
    }

    private List<PixelPosition> fly(final Boomerang boomerang, final int ticks) {
        final List<PixelPosition> path = new ArrayList<>();
        for (int tick = 0; tick < ticks; tick++) {
            world.getProjectiles().postCollision();
            path.add(boomerang.getPosition());
        }
        return path;
    }

    private void assertOffset(final List<PixelPosition> path, final int advance, final double dx, final double dy) {
        final PixelPosition position = path.get(advance - 1);
        assertThat(position.x() - HAND_X).as("X after %d ticks", advance).isCloseTo(dx, within(TOLERANCE));
        assertThat(position.y() - HAND_Y).as("Y after %d ticks", advance).isCloseTo(dy, within(TOLERANCE));
    }
}
