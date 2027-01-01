package house.x1337.app.smb3.game.object.level.enemy.brother.hammer;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother.HIGH_JUMP_PASS_THROUGH_TICKS;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother.HIGH_JUMP_Y_VELOCITY;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother.JUMP_WAIT_TICKS;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother.SMALL_JUMP_PASS_THROUGH_TICKS;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother.SMALL_JUMP_Y_VELOCITY;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrotherTestWorld.BROTHER_X;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** How the Hammer Brother paces, faces the player, steps his legs and jumps through platforms. */
class HammerBrotherMotionTest {
    private static final double TOLERANCE = 1e-9;
    private static final int GRAVITY = 3;

    private HammerBrotherTestWorld world;

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("He paces left at 6 for 63 ticks, then right at 6 for 64")
    void pacesBackAndForth() {
        // Prepare
        world = new HammerBrotherTestWorld();
        final HammerBrother brother = world.groundedBrother();

        // Execute
        world.tick(brother, 63);
        final double leftmost = brother.getPosition().x();
        world.tick(brother, 64);

        // Verify
        assertThat(leftmost).isCloseTo(BROTHER_X - 63 * 6 / 16.0, within(TOLERANCE));
        assertThat(brother.getPosition().x()).isCloseTo(leftmost + 64 * 6 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("He turns to the player on the very next tick")
    void facesThePlayerEveryTick() {
        // Prepare
        world = new HammerBrotherTestWorld();
        final LevelScenePlayer player = world.playerAt(BROTHER_X + 64, BODY_Y);
        final HammerBrother brother = world.groundedBrother();
        world.tick(brother);
        final boolean facingRightBefore = brother.isFacingRight();

        // Execute
        player.getPosition().setX(BROTHER_X - 64);
        world.tick(brother);

        // Verify
        assertThat(facingRightBefore).isTrue();
        assertThat(brother.isFacingRight()).isFalse();
    }

    @Test
    @DisplayName("His legs change every 16 ticks on the ground")
    void legsChangeEverySixteenGroundTicks() {
        // Prepare - the first tick finds the floor, the next ones stand on it
        world = new HammerBrotherTestWorld();
        final HammerBrother brother = world.groundedBrother();

        // Execute
        world.tick(brother, 16);
        final int frameBefore = brother.walkFrameIndex();
        world.tick(brother);

        // Verify
        assertThat(frameBefore).isZero();
        assertThat(brother.walkFrameIndex()).isOne();
    }

    @Test
    @DisplayName("Low in a level 27 rows tall he jumps high, and waits 192 to 254 ticks for the next jump")
    void jumpsHighWhenLow() {
        // Prepare
        world = new HammerBrotherTestWorld(27);
        final HammerBrother brother = world.brother();

        // Execute - the first tick finds the floor, the second jumps
        world.tick(brother, 2);

        // Verify
        assertThat(brother.getVelocity().y()).isEqualTo(HIGH_JUMP_Y_VELOCITY + GRAVITY);
        assertThat(brother.getPassThroughTicks()).isEqualTo(HIGH_JUMP_PASS_THROUGH_TICKS);
        assertThat(brother.getJumpWaitTicks()).isBetween(JUMP_WAIT_TICKS, JUMP_WAIT_TICKS + 62);
        assertThat(brother.getJumpWaitTicks() % 2).isZero();
    }

    @Test
    @DisplayName("Near the top of his band he jumps small")
    void jumpsSmallWhenHigh() {
        // Prepare - in a 20-row level his figure's top is 16 px into a band
        world = new HammerBrotherTestWorld(20);
        final HammerBrother brother = world.brother();

        // Execute
        world.tick(brother, 2);

        // Verify
        assertThat(brother.getVelocity().y()).isEqualTo(SMALL_JUMP_Y_VELOCITY + GRAVITY);
        assertThat(brother.getPassThroughTicks()).isEqualTo(SMALL_JUMP_PASS_THROUGH_TICKS);
    }

    @Test
    @DisplayName("A high jump rises 99 px through the platform above and lands on it")
    void highJumpLandsOnThePlatformAbove() {
        // Prepare
        world = new HammerBrotherTestWorld(27);
        world.floorAt(7);
        final HammerBrother brother = world.brother();

        // Execute
        world.tick(brother, 33);
        final double apex = brother.getPosition().y();
        world.tick(brother, 30);

        // Verify
        assertThat(apex).isCloseTo(BODY_Y - 99, within(TOLERANCE));
        assertThat(brother.getPosition().y()).isCloseTo(6 * 16.0, within(TOLERANCE));
        assertThat(brother.isGrounded()).isTrue();
    }

    @Test
    @DisplayName("A small jump drops through the platform he stood on to the floor below")
    void smallJumpDropsThroughThePlatform() {
        // Prepare
        world = new HammerBrotherTestWorld(20);
        world.floorAt(16);
        final HammerBrother brother = world.brother();

        // Execute
        world.tick(brother, 80);

        // Verify
        assertThat(brother.getPosition().y()).isCloseTo(15 * 16.0, within(TOLERANCE));
        assertThat(brother.isGrounded()).isTrue();
    }
}
