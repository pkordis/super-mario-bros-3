package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.OSCILLATE_HORIZONTALLY_LONG;
import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.OSCILLATE_HORIZONTALLY_SHORT;
import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.OSCILLATE_VERTICALLY_LONG;
import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.OSCILLATE_VERTICALLY_SHORT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * An oscillating wooden platform's motion and its riders. The platform is placed on cell (10, 8), so its top-left is
 * at pixel (160, 128): a player stands on it at Y 96. A long sweep, from one standstill to the other, takes 128 ticks
 * and a short one 98.
 */
@TestInstance(PER_CLASS)
class WoodenPlatformOscillationTest {
    private static final double TOLERANCE = 1e-9;
    private static final double LEFT = 160;
    private static final double TOP = 128;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final List<LevelScenePlayer> players = new ArrayList<>();
    private WoodenPlatform platform;

    @BeforeEach
    void prepare() {
        players.clear();
        doReturn(players).when(gameEngine).getAllPlayers();
        platform = new WoodenPlatform(gameEngine, of(10, 8));
        platform.init();
        platform.setSpawnedIntoScene(true);
    }

    Stream<Arguments> modes() {
        return Stream.of(
            Arguments.of(OSCILLATE_HORIZONTALLY_LONG, true, 96.0, 128, 66),
            Arguments.of(OSCILLATE_HORIZONTALLY_SHORT, true, 66.0, 98, 36),
            Arguments.of(OSCILLATE_VERTICALLY_LONG, false, 96.0, 128, 66),
            Arguments.of(OSCILLATE_VERTICALLY_SHORT, false, 66.0, 98, 36)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("modes")
    @DisplayName("The platform sets off left or up and swings between its placement and the far end of its travel")
    void thePlatformSwingsBetweenItsPlacementAndTheFarEnd(
        final WoodenPlatformBehaviour mode,
        final boolean horizontal,
        final double travel,
        final int sweepTicks,
        final int fullSpeedTicks
    ) {
        // Prepare
        platform.dress(parts(), mode);
        double nearest = Double.NEGATIVE_INFINITY;
        double farthest = 0;

        // Execute & Verify
        for (int tick = 1; tick <= 6 * sweepTicks; tick++) {
            platform.motionUpdate();
            final double offset = horizontal ? platform.getPosition().x() - LEFT : platform.getPosition().y() - TOP;
            final double across = horizontal ? platform.getPosition().y() - TOP : platform.getPosition().x() - LEFT;
            assertThat(across).as("It never leaves its axis").isCloseTo(0.0, within(TOLERANCE));
            nearest = Math.max(nearest, offset);
            farthest = Math.min(farthest, offset);
            if (tick == 1) {
                assertThat(offset).as("It sets off left or up").isNegative();
            }
            if (tick % (2 * sweepTicks) == sweepTicks) {
                assertThat(offset).as("At the far end after a sweep").isCloseTo(-travel, within(TOLERANCE));
            }
            if (tick % (2 * sweepTicks) == 0) {
                assertThat(offset).as("Back on its placement after two sweeps").isCloseTo(0.0, within(TOLERANCE));
            }
        }
        assertThat(nearest).as("Never past its placement").isCloseTo(0.0, within(TOLERANCE));
        assertThat(farthest).as("Never past the far end").isCloseTo(-travel, within(TOLERANCE));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("modes")
    @DisplayName("The platform holds its top speed of one pixel a tick for the mode's full-speed ticks on each sweep")
    void thePlatformHoldsItsTopSpeed(
        final WoodenPlatformBehaviour mode,
        final boolean horizontal,
        final double travel,
        final int sweepTicks,
        final int fullSpeedTicks
    ) {
        // Prepare
        platform.dress(parts(), mode);

        // Execute
        final List<Integer> speeds = speedsOver(2 * sweepTicks, horizontal);

        // Verify
        assertThat(speeds.subList(0, sweepTicks).stream().filter(speed -> speed == -16).count())
            .isEqualTo(fullSpeedTicks);
        assertThat(speeds.subList(sweepTicks, 2 * sweepTicks).stream().filter(speed -> speed == 16).count())
            .isEqualTo(fullSpeedTicks);
        assertThat(speeds).allSatisfy(speed -> assertThat(Math.abs(speed)).isLessThanOrEqualTo(16));
    }

    @Test
    @DisplayName("The platform speeds up by a sixteenth of a pixel every other tick from rest")
    void thePlatformSpeedsUpEveryOtherTick() {
        // Prepare
        platform.dress(parts(), OSCILLATE_HORIZONTALLY_LONG);

        // Execute
        final List<Integer> speeds = speedsOver(6, true);

        // Verify
        assertThat(speeds).containsExactly(-1, -1, -2, -2, -3, -3);
    }

    @Test
    @DisplayName("Slowing down to a standstill at the far end mirrors speeding up from the placement")
    void slowingDownMirrorsSpeedingUp() {
        // Prepare
        platform.dress(parts(), OSCILLATE_HORIZONTALLY_LONG);

        // Execute
        final List<Integer> speeds = speedsOver(128, true);

        // Verify
        final List<Integer> speedingUp = new ArrayList<>(speeds.subList(0, 30));
        final List<Integer> slowingDown = new ArrayList<>(speeds.subList(96, 126));
        Collections.reverse(slowingDown);
        assertThat(slowingDown).isEqualTo(speedingUp);
        assertThat(speeds.subList(126, 128)).as("At rest at the far end").containsExactly(0, 0);
    }

    @Test
    @DisplayName("A horizontal platform carries its rider sideways and never falls, however long it is stood on")
    void aHorizontalPlatformCarriesItsRiderSideways() {
        // Prepare
        platform.dress(parts(), OSCILLATE_HORIZONTALLY_LONG);
        final PlayerPosition position = positionAt(LEFT + 10, TOP - 32);
        final LevelScenePlayer player = player(position);
        players.add(player);

        // Execute
        for (int tick = 0; tick < 200; tick++) {
            platform.carry(player);
            platform.motionUpdate();
        }

        // Verify
        assertThat(platform.getPosition().y()).as("It never falls").isCloseTo(TOP, within(TOLERANCE));
        assertThat(position.getX() - platform.getPosition().x()).isCloseTo(10.0, within(TOLERANCE));
        assertThat(position.getY()).isCloseTo(TOP - 32, within(TOLERANCE));
    }

    @Test
    @DisplayName("A vertical platform carries its rider up and down, feet on its top, and not sideways")
    void aVerticalPlatformCarriesItsRiderUpAndDown() {
        // Prepare
        platform.dress(parts(), OSCILLATE_VERTICALLY_LONG);
        final PlayerPosition position = positionAt(LEFT + 10, TOP - 32);
        final LevelScenePlayer player = player(position);
        players.add(player);

        // Execute & Verify
        for (int tick = 0; tick < 200; tick++) {
            platform.carry(player);
            platform.motionUpdate();
            assertThat(position.getY()).isCloseTo(platform.getPosition().y() - 32, within(TOLERANCE));
        }
        assertThat(position.getX()).isCloseTo(LEFT + 10, within(TOLERANCE));
    }

    private List<Integer> speedsOver(final int ticks, final boolean horizontal) {
        final List<Integer> speeds = new ArrayList<>();
        for (int tick = 0; tick < ticks; tick++) {
            platform.motionUpdate();
            speeds.add(horizontal ? platform.getVelocity().x() : platform.getVelocity().y());
        }
        return speeds;
    }

    private LevelScenePlayer player(final PlayerPosition position) {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(new PlayerRuntimeState());
        when(player.isLarge()).thenReturn(true);
        when(player.getObjectCollisionBounds()).thenAnswer(invocation -> new AxisAlignedBoundingBox(
            position.getX() + 3,
            position.getY() + 5,
            position.getX() + 13,
            position.getY() + 30
        ));
        return player;
    }

    private PlayerPosition positionAt(final double x, final double y) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(x);
        position.setY(y);
        return position;
    }

    private Tile[][] parts() {
        return new Tile[][] {{
            Tile.builder().id(1).build(),
            Tile.builder().id(2).build(),
            Tile.builder().id(3).build()
        }};
    }
}
