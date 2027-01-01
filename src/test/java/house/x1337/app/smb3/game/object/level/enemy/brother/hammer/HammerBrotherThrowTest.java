package house.x1337.app.smb3.game.object.level.enemy.brother.hammer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static house.x1337.app.smb3.enumeration.LevelType.HAMMER_BRO;
import static house.x1337.app.smb3.game.object.level.enemy.brother.base.ThrowingBrotherFamilyEnemy.ARM_RAISED_TICKS;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrotherTestWorld.BROTHER_X;
import static house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrotherTestWorld.FLOOR_ROW;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The throws: a counter that 7 of every 8 level ticks advance, a throw every 32 counts on the ground and every 64 in
 * the air, and a throw refused only when he is partly off the screen sideways.
 */
class HammerBrotherThrowTest {
    private HammerBrotherTestWorld world;

    @BeforeEach
    void prepare() {
        world = new HammerBrotherTestWorld();
        world.playerAt(BROTHER_X + 64, 0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("On the ground he throws at counts 31 and 63: ticks 35 and 71")
    void throwsEveryThirtyTwoCountsOnTheGround() {
        // Prepare
        final HammerBrother brother = world.groundedBrother();

        // Execute
        final List<Integer> throwTicks = throwTicksWithin(brother, 80);

        // Verify
        assertThat(throwTicks).containsExactly(35, 71);
    }

    @Test
    @DisplayName("In the air he throws at counts 31 and 95: ticks 35 and 108")
    void throwsEverySixtyFourCountsInTheAir() {
        // Prepare
        world.noFloorAt(FLOOR_ROW);
        final HammerBrother brother = world.groundedBrother();

        // Execute
        final List<Integer> throwTicks = throwTicksWithin(brother, 120);

        // Verify
        assertThat(throwTicks).containsExactly(35, 108);
    }

    @Test
    @DisplayName("A throw puts a hammer in his hand, aimed at the player")
    void aThrowPutsAHammerInHisHand() {
        // Prepare
        final HammerBrother brother = world.groundedBrother();

        // Execute
        world.tick(brother, 35);

        // Verify
        final var hammer = world.hammer().orElseThrow();
        assertThat(hammer.isHeld()).isTrue();
        assertThat(hammer.getVelocity().x()).isEqualTo(18);
        assertThat(hammer.getVelocity().y()).isEqualTo(-48);
        assertThat(hammer.getPosition()).isEqualTo(brother.handPosition());
    }

    @Test
    @DisplayName("Partly off the screen sideways he raises his arm but throws nothing")
    void noThrowWhenSidewaysOffTheScreen() {
        // Prepare
        final HammerBrother brother = world.groundedBrother();
        world.viewAt(BROTHER_X, 0);

        // Execute
        world.tick(brother, 35);

        // Verify
        assertThat(brother.getArmRaisedTicks()).isEqualTo(ARM_RAISED_TICKS);
        assertThat(world.hammer()).isEmpty();
    }

    @Test
    @DisplayName("Partly off the screen only vertically he still throws")
    void throwsWhenOnlyVerticallyOffTheScreen() {
        // Prepare
        final HammerBrother brother = world.groundedBrother();
        world.viewAt(0, BODY_Y);

        // Execute
        world.tick(brother, 35);

        // Verify
        assertThat(world.hammer()).isPresent();
    }

    @Test
    @DisplayName("In a Hammer Bro scene the throw counter starts at a random count, elsewhere at 0")
    void throwCounterStartsRandomInABattle() {
        // Prepare
        final HammerBrother elsewhere = world.brother();
        world.sceneOfType(HAMMER_BRO);

        // Execute
        final HammerBrother inABattle = world.brother();

        // Verify
        assertThat(elsewhere.getThrowCounter()).isZero();
        assertThat(inABattle.getThrowCounter()).isEqualTo(new Random(1).nextInt(256));
    }

    private List<Integer> throwTicksWithin(final HammerBrother brother, final int ticks) {
        final List<Integer> throwTicks = new ArrayList<>();
        for (int tick = 1; tick <= ticks; tick++) {
            world.tick(brother);
            if (brother.getArmRaisedTicks() == ARM_RAISED_TICKS) {
                throwTicks.add(tick);
            }
        }
        return throwTicks;
    }
}
