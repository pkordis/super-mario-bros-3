package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.game.object.level.platform.CableRideState.FALLING;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.RIDING;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.STILL;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.WAITING;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A cable-bound wooden platform riding its cable. The stamp is placed with its top-left cell on (2, 2), so its center
 * is pixel (64, 48). The plank's center rides the cable, and the plank's top-left corner is 24 px left of and 8 px
 * above it: on (64, 48) the plank is at (40, 40).
 */
class CableBoundWoodenPlatformTest {
    private static final double TOLERANCE = 1e-9;
    private static final int CABLE_Y = 48;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final List<LevelScenePlayer> players = new ArrayList<>();
    private CableBoundWoodenPlatform platform;

    @BeforeEach
    void prepare() {
        doReturn(players).when(gameEngine).getAllPlayers();
        platform = new CableBoundWoodenPlatform(gameEngine, of(2, 2));
        platform.init();
        platform.setSpawnedIntoScene(true);
    }

    @Test
    @DisplayName("The plank is three tiles wide and one high, inset 8 px into its four by two stamp")
    void thePlankIsInsetInItsStamp() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork());

        // Execute
        final AxisAlignedBoundingBox bounds = platform.getBounds();

        // Verify
        assertThat(bounds.left()).isCloseTo(40.0, within(TOLERANCE));
        assertThat(bounds.top()).isCloseTo(40.0, within(TOLERANCE));
        assertThat(bounds.right() - bounds.left()).isCloseTo(48.0, within(TOLERANCE));
        assertThat(bounds.bottom() - bounds.top()).isCloseTo(16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("With no cable under its center the platform stays where it was placed")
    void withNoCableThePlatformStaysStill() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork());

        // Execute
        for (int tick = 0; tick < 10; tick++) {
            platform.motionUpdate();
        }

        // Verify
        assertThat(platform.getState()).isEqualTo(STILL);
        assertPlankCenterAt(64, 48);
    }

    @Test
    @DisplayName("Between two cogs, one set to start it, the platform starts at once, a pixel a tick, and turns back at "
        + "each cog")
    void betweenTwoCogsThePlatformGoesBackAndForth() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork().horizontal(48, 95, CABLE_Y).cog(2, 3).autoStartCog(6, 3));

        // Execute & Verify
        platform.motionUpdate();
        assertThat(platform.getState()).isEqualTo(RIDING);
        assertPlankCenterAt(65, CABLE_Y);
        tick(30);
        assertPlankCenterAt(95, CABLE_Y);
        platform.motionUpdate();
        assertPlankCenterAt(94, CABLE_Y);
        tick(46);
        assertPlankCenterAt(48, CABLE_Y);
        platform.motionUpdate();
        assertPlankCenterAt(49, CABLE_Y);
    }

    @Test
    @DisplayName("Between two cogs neither set to start it, the platform waits until a player stands on it")
    void betweenTwoPlainCogsThePlatformWaitsForAPlayer() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork().horizontal(48, 95, CABLE_Y).cog(2, 3).cog(6, 3));
        tick(20);
        assertThat(platform.getState()).isEqualTo(WAITING);
        assertPlankCenterAt(64, CABLE_Y);
        final LevelScenePlayer player = player(positionAt(60, 40 - 32));

        // Execute & Verify
        platform.carry(player);
        platform.motionUpdate();
        assertThat(platform.getState()).isEqualTo(RIDING);
        assertPlankCenterAt(64, CABLE_Y);
        tick(31);
        assertPlankCenterAt(95, CABLE_Y);
        platform.motionUpdate();
        assertPlankCenterAt(94, CABLE_Y);
    }

    @Test
    @DisplayName("With one cog the platform waits until a player stands on it, and moves from the next tick")
    void withOneCogThePlatformWaitsForAPlayer() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork().horizontal(48, 100, CABLE_Y).cog(2, 3));
        tick(20);
        assertThat(platform.getState()).isEqualTo(WAITING);
        assertPlankCenterAt(64, CABLE_Y);
        final LevelScenePlayer player = player(positionAt(60, 40 - 32));

        // Execute & Verify
        platform.carry(player);
        platform.motionUpdate();
        assertThat(platform.getState()).isEqualTo(RIDING);
        assertPlankCenterAt(64, CABLE_Y);
        platform.carry(player);
        platform.motionUpdate();
        assertPlankCenterAt(65, CABLE_Y);
        assertThat(player.getPosition().getX()).as("The rider is carried along").isCloseTo(61.0, within(TOLERANCE));
        tick(10);
        assertPlankCenterAt(75, CABLE_Y);
    }

    @Test
    @DisplayName("Running off a free end, the platform falls ever faster, a sixteenth of a pixel more each tick")
    void offAFreeEndThePlatformFalls() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork().horizontal(48, 70, CABLE_Y).cog(2, 3));
        platform.carry(player(positionAt(60, 40 - 32)));
        platform.motionUpdate();
        tick(6);
        assertPlankCenterAt(70, CABLE_Y);

        // Execute & Verify
        platform.motionUpdate();
        assertThat(platform.getState()).isEqualTo(FALLING);
        assertThat(platform.getPosition().y()).as("It stops on the tick it runs out of cable").isCloseTo(40.0,
            within(TOLERANCE));
        tick(3);
        assertThat(platform.getPosition().x()).isCloseTo(70.0 - 24, within(TOLERANCE));
        assertThat(platform.getPosition().y())
            .as("It falls by 1, 2 then 3 sixteenths of a pixel")
            .isCloseTo(40.0 + 6 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A falling platform never falls faster than four pixels a tick")
    void aFallingPlatformHasATerminalSpeed() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork().horizontal(48, 70, CABLE_Y).cog(2, 3));
        platform.carry(player(positionAt(60, 40 - 32)));
        tick(200);
        final double before = platform.getPosition().y();

        // Execute
        platform.motionUpdate();

        // Verify
        assertThat(platform.getPosition().y() - before).isCloseTo(4.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("On a loop the platform starts at once, first goes right and never stops")
    void onALoopThePlatformGoesRound() {
        // Prepare
        platform = new CableBoundWoodenPlatform(gameEngine, of(2, 1));
        platform.init();
        platform.setSpawnedIntoScene(true);
        platform.setCableNetwork(new FakeCableNetwork().rectangle(40, 30, 90, 60));

        // Execute & Verify
        platform.motionUpdate();
        assertThat(platform.getState()).isEqualTo(RIDING);
        assertPlankCenterAt(65, 30);
        tick(24);
        assertPlankCenterAt(89, 30);
        platform.motionUpdate();
        assertPlankCenterAt(90, 31);
        tick(156);
        assertPlankCenterAt(90, 31);
        assertThat(platform.getState()).isEqualTo(RIDING);
    }

    @Test
    @DisplayName("It is drawn from where it was at the start of its last tick, and where it is when it holds still")
    void itIsDrawnFromWhereItWasAtTheStartOfTheTick() {
        // Prepare
        platform.setCableNetwork(new FakeCableNetwork().horizontal(48, 95, CABLE_Y).autoStartCog(2, 3).cog(6, 3));
        platform.motionUpdate();

        // Execute
        platform.motionUpdate();

        // Verify
        assertThat(platform.getDrawnFrom().x() + 24).as("Drawn from").isCloseTo(65, within(TOLERANCE));
        assertPlankCenterAt(66, CABLE_Y);
        platform.holdStill();
        assertThat(platform.getDrawnFrom()).isEqualTo(platform.getPosition());
    }
    private void tick(final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            platform.motionUpdate();
        }
    }

    private void assertPlankCenterAt(final int x, final int y) {
        assertThat(platform.getPosition().x() + 24).as("Plank center X").isCloseTo(x, within(TOLERANCE));
        assertThat(platform.getPosition().y() + 8).as("Plank center Y").isCloseTo(y, within(TOLERANCE));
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
}
