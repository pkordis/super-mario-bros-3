package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.PlayerMovement.FALLING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.DRIFT_LEFT_FALL_ONCE_STOOD_ON;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A wooden platform's motion and its contact with a player. The platform is placed on cell (4, 6), so its box is
 * pixels (64, 96) to (111, 111) and its top is at Y 96: a player stands on it at Y 64.
 */
class WoodenPlatformTest {
    private static final double TOLERANCE = 1e-9;
    private static final double TOP = 96;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final List<LevelScenePlayer> players = new ArrayList<>();
    private final WoodenPlatformMotionManager manager = new WoodenPlatformMotionManager();
    private WoodenPlatform platform;

    @BeforeEach
    void prepare() {
        doReturn(players).when(gameEngine).getAllPlayers();
        doReturn(List.of(manager)).when(gameEngine).getMotionManagers();
        platform = new WoodenPlatform(gameEngine, of(4, 6));
        platform.init();
        platform.setSpawnedIntoScene(true);
        manager.spawn(platform);
    }

    @Test
    @DisplayName("A platform without a behaviour stays where it was placed")
    void aPlatformWithoutABehaviourStaysStill() {
        // Prepare
        platform.dress(parts(), null);

        // Execute
        for (int tick = 0; tick < 10; tick++) {
            platform.motionUpdate();
        }

        // Verify
        assertThat(platform.getPosition().x()).isCloseTo(64.0, within(TOLERANCE));
        assertThat(platform.getPosition().y()).isCloseTo(TOP, within(TOLERANCE));
    }

    @Test
    @DisplayName("A drifting platform moves left half a pixel a tick while nobody stands on it")
    void aDriftingPlatformMovesLeft() {
        // Prepare
        platform.dress(parts(), DRIFT_LEFT_FALL_ONCE_STOOD_ON);

        // Execute
        for (int tick = 0; tick < 4; tick++) {
            platform.motionUpdate();
        }

        // Verify
        assertThat(platform.getPosition().x()).isCloseTo(62.0, within(TOLERANCE));
        assertThat(platform.getPosition().y()).isCloseTo(TOP, within(TOLERANCE));
    }

    @Test
    @DisplayName("Once stood on, the platform stops and falls ever faster, whether or not the player stays")
    void aPlatformStoodOnStopsAndFalls() {
        // Prepare
        platform.dress(parts(), DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        final LevelScenePlayer player = player(positionAt(70, TOP - 32, 0, 0));
        platform.carry(player);

        // Execute & Verify
        platform.motionUpdate();
        assertThat(platform.getPosition().x()).as("It still drifts on the tick it is stood on").isCloseTo(63.5,
            within(TOLERANCE));
        assertThat(platform.getPosition().y()).isCloseTo(TOP, within(TOLERANCE));
        platform.motionUpdate();
        platform.motionUpdate();
        platform.motionUpdate();
        assertThat(platform.getPosition().x()).as("Then it no longer drifts").isCloseTo(63.5, within(TOLERANCE));
        assertThat(platform.getPosition().y())
            .as("It falls by 1, 2 then 3 sixteenths of a pixel")
            .isCloseTo(TOP + 6 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A falling platform never falls faster than four pixels a tick")
    void aFallingPlatformHasATerminalSpeed() {
        // Prepare
        platform.dress(parts(), DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        platform.carry(player(positionAt(70, TOP - 32, 0, 0)));
        for (int tick = 0; tick < 100; tick++) {
            platform.motionUpdate();
        }
        final double before = platform.getPosition().y();

        // Execute
        platform.motionUpdate();

        // Verify
        assertThat(platform.getPosition().y() - before).isCloseTo(4.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A player standing on the platform is carried along with it, feet on its top")
    void thePlatformCarriesItsRider() {
        // Prepare
        platform.dress(parts(), DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        final PlayerPosition position = positionAt(70, TOP - 32, 0, 0);
        final LevelScenePlayer player = player(position);
        players.add(player);
        platform.carry(player);

        // Execute
        platform.motionUpdate();

        // Verify
        assertThat(position.getX()).isCloseTo(69.5, within(TOLERANCE));
        assertThat(position.getY()).isCloseTo(TOP - 32, within(TOLERANCE));
    }

    @Test
    @DisplayName("A rising player hitting the platform's bottom is sent back down")
    void aRisingPlayerBumpsTheirHead() {
        // Prepare
        platform.dress(parts(), null);
        final PlayerPosition position = positionAt(70, TOP + 10, 0, -3);
        players.add(player(position));

        // Execute
        platform.motionUpdate();

        // Verify
        assertThat(position.getDY()).isCloseTo(1.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A player at the side of a drifting platform is pushed out ahead of it, at its speed")
    void aPlayerAtTheSideIsPushed() {
        // Prepare
        platform.dress(parts(), DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        // The player's box spans X + 3 to X + 13: at X 52 it reaches 1 px into the platform's left edge at 64
        final PlayerPosition position = positionAt(52, TOP - 4, 0, 0);
        players.add(player(position));

        // Execute
        platform.motionUpdate();

        // Verify
        assertThat(position.getX() + 13).as("The player's right edge is on the platform's left edge")
            .isCloseTo(platform.getPosition().x(), within(TOLERANCE));
        assertThat(position.getDX()).isCloseTo(-0.5, within(TOLERANCE));
    }

    @Test
    @DisplayName("A player falling onto the platform lands on it and is handed to it to be carried")
    void aFallingPlayerLandsOnThePlatform() {
        // Prepare
        platform.dress(parts(), DRIFT_LEFT_FALL_ONCE_STOOD_ON);
        final PlayerPosition position = positionAt(70, TOP - 33, 0, 3);
        position.snapshotPrevious();
        position.addToY(3);
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setTo(FALLING);
        final LevelScenePlayer player = player(position, runtimeState);

        // Execute
        collisionGrid().handleCollision(player, false);

        // Verify
        assertThat(position.getY()).isCloseTo(TOP - 32, within(TOLERANCE));
        assertThat(position.getDY()).isCloseTo(0.0, within(TOLERANCE));
        assertThat(runtimeState.isInAir()).as("The player is on the ground").isFalse();
        assertThat(platform.getRiders()).containsExactly(player);
    }

    @Test
    @DisplayName("A player whose feet the platform rose into on its last tick still lands on it")
    void aPlayerTheRisingPlatformMetLandsOnIt() {
        // Prepare
        platform.dress(parts(), null);
        platform.setDrawnFrom(platform.getPosition().plusY(1));
        final PlayerPosition position = positionAt(70, TOP + 0.5 - 32, 0, 1.5);
        position.snapshotPrevious();
        position.addToY(1.5);
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setTo(FALLING);
        final LevelScenePlayer player = player(position, runtimeState);

        // Execute
        collisionGrid().handleCollision(player, false);

        // Verify
        assertThat(position.getY()).isCloseTo(TOP - 32, within(TOLERANCE));
        assertThat(runtimeState.isInAir()).isFalse();
        assertThat(platform.getRiders()).containsExactly(player);
    }

    @Test
    @DisplayName("A player whose feet were below the platform's top at the start of the tick does not land on it")
    void aPlayerBelowTheTopDoesNotLand() {
        // Prepare
        platform.dress(parts(), null);
        final PlayerPosition position = positionAt(70, TOP - 20, 0, 2);
        position.snapshotPrevious();
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setTo(JUMPING);
        final LevelScenePlayer player = player(position, runtimeState);

        // Execute
        collisionGrid().handleCollision(player, false);

        // Verify
        assertThat(runtimeState.isInAir()).isTrue();
        assertThat(platform.getRiders()).isEmpty();
    }

    @Test
    @DisplayName("A player beside the platform's top does not stand on it")
    void aPlayerBesideTheTopDoesNotLand() {
        // Prepare
        platform.dress(parts(), null);
        // The feet span X + 4 to X + 11: at X 112 they start right of the platform's right edge
        final PlayerPosition position = positionAt(108, TOP - 32, 0, 0);
        position.snapshotPrevious();
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        final LevelScenePlayer player = player(position, runtimeState);

        // Execute
        collisionGrid().handleCollision(player, false);

        // Verify
        assertThat(platform.getRiders()).isEmpty();
        assertThat(runtimeState.isInAir()).as("Walked off its edge").isTrue();
    }

    private StaticEnvironmentCollisionGrid collisionGrid() {
        final StaticEnvironmentCollisionGrid grid = new StaticEnvironmentCollisionGrid(
            gameEngine,
            new PowerSwitchTimeWindow()
        );
        grid.setObjects(emptyGrid());
        grid.setUnderlayObjects(emptyGrid());
        grid.setDimensions(new LevelSceneDimensions(16, 12));
        return grid;
    }

    private LevelObject[][] emptyGrid() {
        final LevelObject[][] objects = new LevelObject[12][16];
        for (final LevelObject[] row : objects) {
            Arrays.fill(row, EMPTY_LEVEL_OBJECT);
        }
        return objects;
    }

    private LevelScenePlayer player(final PlayerPosition position) {
        return player(position, new PlayerRuntimeState());
    }

    private LevelScenePlayer player(final PlayerPosition position, final PlayerRuntimeState runtimeState) {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.isLarge()).thenReturn(true);
        when(player.getObjectCollisionBounds()).thenAnswer(invocation -> new AxisAlignedBoundingBox(
            position.getX() + 3,
            position.getY() + 5,
            position.getX() + 13,
            position.getY() + 30
        ));
        return player;
    }

    private PlayerPosition positionAt(final double x, final double y, final double dx, final double dy) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(x);
        position.setY(y);
        position.setDX(dx);
        position.setDY(dy);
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
