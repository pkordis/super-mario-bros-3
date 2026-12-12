package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrother.HOP_Y_VELOCITY;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_ROW;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_COLUMN;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_X;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The patrol: a stop, 64 ticks right at half a pixel a tick, a stop of 16, 64 ticks left and a stop of 16 again. The
 * speed set on one tick moves him on the next.
 */
class BoomerangBrotherPatrolTest {
    private static final double TOLERANCE = 1e-9;

    private BoomerangBrotherTestWorld world;

    @BeforeEach
    void prepare() {
        world = new BoomerangBrotherTestWorld();
        world.playerAt(0, 0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("Walks 32 px right, stops for 16 ticks, walks 32 px back and stops again: a 160-tick cycle")
    void walksItsPatrol() {
        // Prepare - the first tick ends the opening stop
        final BoomerangBrother brother = world.brother(0);

        // Execute & Verify
        world.tick(brother, 66);
        assertThat(brother.getPosition().x()).as("After the walk right").isCloseTo(BROTHER_X + 32, within(TOLERANCE));
        world.tick(brother, 16);
        assertThat(brother.getPosition().x()).as("After the stop").isCloseTo(BROTHER_X + 32, within(TOLERANCE));
        world.tick(brother, 1);
        assertThat(brother.getPosition().x()).isCloseTo(BROTHER_X + 31.5, within(TOLERANCE));
        world.tick(brother, 63);
        assertThat(brother.getPosition().x()).as("After the walk left").isCloseTo(BROTHER_X, within(TOLERANCE));
        world.tick(brother, 14);
        assertThat(brother.getPatrolStage()).isZero();
        world.tick(brother, 1);
        assertThat(brother.getPatrolStage()).as("Tick 161 starts the cycle again").isEqualTo(1);
        assertThat(brother.getPosition().x()).isCloseTo(BROTHER_X, within(TOLERANCE));
    }

    @Test
    @DisplayName("Starts from whichever patrol stage he was given, so brothers placed together are out of step")
    void startsFromItsStage() {
        // Prepare - the walk left, with its timer already run out
        final BoomerangBrother brother = world.brother(3);

        // Execute
        world.tick(brother, 1);

        // Verify
        assertThat(brother.getVelocity().x()).isEqualTo(-8);
        assertThat(brother.getPatrolStage()).isZero();
        assertThat(brother.getPatrolTicks()).isEqualTo(16);
    }

    @Test
    @DisplayName("A new brother takes a random patrol stage out of the four")
    void aNewBrotherTakesARandomStage() {
        // Prepare
        final RandomGenerator random = mock(RandomGenerator.class);
        when(random.nextInt(4)).thenReturn(2);
        final BoomerangBrother brother = new BoomerangBrother(world.getGameEngine(), of(BROTHER_COLUMN, BODY_ROW));
        brother.setRandom(random);

        // Execute
        brother.init();

        // Verify
        assertThat(brother.getPatrolStage()).isEqualTo(2);
        assertThat(brother.getPosition().y()).isCloseTo(BODY_Y, within(TOLERANCE));
    }

    @Test
    @DisplayName("A wall stops him without turning him round")
    void aWallStopsHim() {
        // Prepare - a wall two tiles to his right, on his body's row
        world.wallAt(BROTHER_COLUMN + 2, BODY_ROW);
        final BoomerangBrother brother = world.brother(0);

        // Execute
        world.tick(brother, 66);

        // Verify
        assertThat(brother.getPosition().x()).isCloseTo(BROTHER_X + 16.5, within(TOLERANCE));
        assertThat(brother.getVelocity().x()).isZero();
        assertThat(brother.getPatrolStage()).as("Stopped at the end of the walk right").isEqualTo(2);
    }

    @Test
    @DisplayName("Faces the closest player every 16 ticks, whichever way he walks")
    void facesTheClosestPlayerEverySixteenTicks() {
        // Prepare - the player on his right as he appears
        final LevelScenePlayer player = world.playerAt(BROTHER_X + 64, BODY_Y);
        final BoomerangBrother brother = world.brother(2);
        assertThat(brother.isFacingRight()).isTrue();
        player.getPosition().setX(BROTHER_X - 64);

        // Execute & Verify - the first tick ends the stop, and he walks left from the second
        world.tick(brother, 15);
        assertThat(brother.isFacingRight()).as("Not before tick 16").isTrue();
        assertThat(brother.getVelocity().x()).isEqualTo(-8);
        world.tick(brother, 1);
        assertThat(brother.isFacingRight()).isFalse();
        player.getPosition().setX(BROTHER_X + 64);
        world.tick(brother, 16);
        assertThat(brother.isFacingRight()).as("Walking left, facing right").isTrue();
        assertThat(brother.getVelocity().x()).isEqualTo(-8);
    }

    @Test
    @DisplayName("Hops 3 px a tick up when a walking tick falls on a multiple of 256 and the coin says so")
    void hopsOnTheTwoHundredFiftySixthTick() {
        // Prepare
        final BoomerangBrother brother = world.brother(0);
        final RandomGenerator random = mock(RandomGenerator.class);
        when(random.nextBoolean()).thenReturn(true);
        brother.setRandom(random);
        world.tick(brother, 2);
        world.skipLevelTicks(252);

        // Execute & Verify
        world.tick(brother, 1);
        assertThat(brother.getVelocity().y()).as("Tick 255").isNotEqualTo(HOP_Y_VELOCITY);
        world.tick(brother, 1);
        assertThat(brother.getVelocity().y()).as("Tick 256").isEqualTo(HOP_Y_VELOCITY);
        world.tick(brother, 1);
        assertThat(brother.getPosition().y()).isCloseTo(BODY_Y - 3, within(TOLERANCE));
        assertThat(brother.isGrounded()).isFalse();
    }

    @Test
    @DisplayName("He lands back on the floor after a hop")
    void landsAfterAHop() {
        // Prepare
        final BoomerangBrother brother = world.brother(0);
        brother.setVelocity(brother.getVelocity().withY(HOP_Y_VELOCITY));

        // Execute
        world.tick(brother, 40);

        // Verify
        assertThat(brother.getPosition().y()).isCloseTo(BODY_Y, within(TOLERANCE));
        assertThat(brother.isGrounded()).isTrue();
    }

    @Test
    @DisplayName("No hop on the 256th tick when the coin says no")
    void noHopOtherwise() {
        // Prepare
        final BoomerangBrother walking = world.brother(0);
        final RandomGenerator no = mock(RandomGenerator.class);
        walking.setRandom(no);
        world.tick(walking, 2);
        world.skipLevelTicks(253);

        // Execute
        world.tick(walking, 1);

        // Verify
        assertThat(walking.getVelocity().y()).isNotEqualTo(HOP_Y_VELOCITY);
    }

    @Test
    @DisplayName("A stopped brother does not hop on the 256th tick")
    void aStoppedBrotherDoesNotHop() {
        // Prepare - a stop made to last past tick 256
        final BoomerangBrother brother = world.brother(1);
        final RandomGenerator yes = mock(RandomGenerator.class);
        when(yes.nextBoolean()).thenReturn(true);
        brother.setRandom(yes);
        world.tick(brother, 1);
        brother.setPatrolTicks(1000);
        world.skipLevelTicks(254);

        // Execute
        world.tick(brother, 1);

        // Verify
        assertThat(brother.getPatrolStage()).isEqualTo(2);
        assertThat(brother.getVelocity().y()).isNotEqualTo(HOP_Y_VELOCITY);
    }

    @Test
    @DisplayName("The legs change every 8 walking ticks and stand still while he stops")
    void theWalkFrames() {
        // Prepare
        final BoomerangBrother brother = world.brother(0);
        world.tick(brother, 1);

        // Execute & Verify
        world.tick(brother, 7);
        assertThat(brother.walkFrameIndex()).isZero();
        world.tick(brother, 1);
        assertThat(brother.walkFrameIndex()).isOne();
        world.tick(brother, 8);
        assertThat(brother.walkFrameIndex()).isZero();
        world.tick(brother, 56);
        final int atTheStop = brother.walkFrameIndex();
        world.tick(brother, 8);
        assertThat(brother.walkFrameIndex()).isEqualTo(atTheStop);
    }
}
