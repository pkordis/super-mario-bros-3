package house.x1337.app.smb3.game.object.level.enemy.brother.hammer;

import house.x1337.app.smb3.game.object.level.projectile.Hammer;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrotherTestWorld.BROTHER_X;
import static house.x1337.app.smb3.game.object.level.projectile.Hammer.HOLD_TICKS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** The hammer: 15 ticks in the hand, then an arc at 18 across and -48 up, 2 more down every tick, spinning. */
class HammerFlightTest {
    private static final double TOLERANCE = 1e-9;
    private static final int THROW_TICK = 35;

    private HammerBrotherTestWorld world;

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("It stays in the hand for 15 ticks, then follows the arc tick by tick")
    void followsTheArc() {
        // Prepare
        final HammerBrother brother = thrower(BROTHER_X + 64);
        world.tick(brother, THROW_TICK + HOLD_TICKS - 1);
        final Hammer hammer = world.hammer().orElseThrow();
        final PixelPosition release = hammer.getPosition();
        final boolean heldUntilNow = hammer.isHeld();

        // Execute & Verify
        assertThat(heldUntilNow).as("Held on its 15th tick").isFalse();
        double y = release.y();
        int ySpeed = -48;
        for (int flightTick = 1; flightTick <= 60; flightTick++) {
            world.tick(brother);
            y += ySpeed / 16.0;
            ySpeed = Math.min(ySpeed + 2, 110);
            assertThat(hammer.getPosition().x())
                .as("X on flight tick %d", flightTick)
                .isCloseTo(release.x() + flightTick * 18 / 16.0, within(TOLERANCE));
            assertThat(hammer.getPosition().y())
                .as("Y on flight tick %d", flightTick)
                .isCloseTo(y, within(TOLERANCE));
        }
    }

    @Test
    @DisplayName("Its eight frames last 4 ticks each, from frame 0 in the hand")
    void spinsThroughEightFrames() {
        // Prepare
        final HammerBrother brother = thrower(BROTHER_X + 64);
        world.tick(brother, THROW_TICK);
        final Hammer hammer = world.hammer().orElseThrow();
        world.tick(brother, HOLD_TICKS - 1);
        final int heldFrame = hammer.frameIndex();

        // Execute & Verify
        assertThat(heldFrame).isZero();
        for (int flightTick = 1; flightTick <= 40; flightTick++) {
            world.tick(brother);
            assertThat(hammer.frameIndex()).as("Frame on flight tick %d", flightTick).isEqualTo(flightTick / 4 % 8);
        }
    }

    @Test
    @DisplayName("Thrown to the left it is drawn mirrored, to the right as it is")
    void mirroredWhenThrownLeft() {
        // Prepare
        final HammerBrother towardsRight = thrower(BROTHER_X + 64);
        world.tick(towardsRight, THROW_TICK);
        final Hammer rightward = world.hammer().orElseThrow();
        world.close();
        final HammerBrother towardsLeft = thrower(BROTHER_X - 64);

        // Execute
        world.tick(towardsLeft, THROW_TICK);

        // Verify
        assertThat(rightward.isFlippedHorizontally()).isFalse();
        assertThat(world.hammer().orElseThrow().isFlippedHorizontally()).isTrue();
        assertThat(world.hammer().orElseThrow().getVelocity().x()).isEqualTo(-18);
    }

    private HammerBrother thrower(final double playerX) {
        world = new HammerBrotherTestWorld();
        world.playerAt(playerX, 0);
        return world.groundedBrother();
    }
}
