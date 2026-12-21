package house.x1337.app.smb3.game.level.area;

import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.spike.WallSpikeLevelObject;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.SoundEffect.CANNONBALL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The players against a moving ceiling. The scene is 16 columns by 12 rows with the floor on row 11 (its top at
 * Y 176); the ceiling is rows 0 to 3, all solid, with a Wall Spike on column 5 of row 3, so its bottom starts at Y 64.
 */
class MovingAreaRuntimeTest {
    private static final int ROWS = 12;
    private static final int COLUMNS = 16;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final LevelObject solid = mock(LevelObject.class);
    private final LevelScenePlayer player = mock(LevelScenePlayer.class);
    private final LevelScene levelScene = mock(LevelScene.class);
    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private StaticEnvironmentCollisionGrid grid;

    @BeforeEach
    void prepare() {
        when(solid.isCollidable()).thenReturn(true);
        final LevelObject[][] objects = new LevelObject[ROWS][COLUMNS];
        final LevelObject[][] underlay = new LevelObject[ROWS][COLUMNS];
        for (int row = 0; row < ROWS; row++) {
            Arrays.fill(underlay[row], EMPTY_LEVEL_OBJECT);
            Arrays.fill(objects[row], row <= 3 || row == 11 ? solid : EMPTY_LEVEL_OBJECT);
        }
        objects[3][5] = new WallSpikeLevelObject(gameEngine, null, of(5, 3));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getAllPlayers()).thenReturn(List.<Player>of(player));
        grid = new StaticEnvironmentCollisionGrid(gameEngine, new PowerSwitchTimeWindow());
        grid.setObjects(objects);
        grid.setUnderlayObjects(underlay);
        grid.setDimensions(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getCollisionGrid()).thenReturn(grid);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.isLarge()).thenReturn(true);
    }

    @Test
    @DisplayName("The area's cells leave the terrain the grid answers for, and the rest stays")
    void theAreaLeavesTheGrid() {
        // Execute
        ceiling();

        // Verify
        assertThat(grid.getLevelObjectAt(of(2, 3))).isEqualTo(EMPTY_LEVEL_OBJECT);
        assertThat(grid.getLevelObjectAt(of(2, 11))).isEqualTo(solid);
    }

    @Test
    @DisplayName("A rising head strikes the area's bottom where the area is now, and is stopped under it")
    void aRisingHeadStrikesTheArea() {
        // Prepare
        final MovingAreaRuntime runtime = ceiling();
        tickUntilOffset(runtime, 20);
        rising(40, 64 + 20 - 6 - 2);

        // Execute
        final boolean struck = runtime.strikeTheHead(player);

        // Verify
        assertThat(struck).isTrue();
        assertThat(runtimeState.isHitCeiling()).isTrue();
        assertThat(position.getY()).as("Head on the bottom, 20 px lower than drawn").isEqualTo(64 + 20 - 6);
        assertThat(position.getDY()).isPositive();
    }

    @Test
    @DisplayName("The head under the area's Wall Spike gets the player hurt")
    void theSpikeHurts() {
        // Prepare
        final MovingAreaRuntime runtime = ceiling();
        rising(5 * 16 - 8 + 2, 64 - 6 - 2);

        // Execute
        runtime.strikeTheHead(player);

        // Verify
        verify(player).getHurt();
    }

    @Test
    @DisplayName("Coming down on a jumping player's head, the area pushes them down with it")
    void itPushesAnAirbornePlayerDown() {
        // Prepare
        final MovingAreaRuntime runtime = ceiling();
        runtimeState.setTo(JUMPING);
        position.setX(40);
        position.setY(64 - 6);

        // Execute
        tickUntilOffset(runtime, 1);

        // Verify
        assertThat(position.getY()).isEqualTo(64 + 1 - 6);
        verify(player, never()).die();
    }

    @Test
    @DisplayName("With less room above the floor than the player's box, the area kills the player")
    void itCrushesAPlayerAgainstTheGround() {
        // Prepare
        final MovingAreaRuntime runtime = ceiling();
        runtimeState.setTo(STILL);
        position.setX(40);
        position.setY(176 - 32);

        // Execute
        tickUntilOffset(runtime, 115);

        // Verify
        verify(player, atLeastOnce()).die();
    }

    @Test
    @DisplayName("Flashing after a hit, a player the area's spikes press into the floor is left under it, not killed")
    void aFlashingPlayerUnderTheSpikesIsSpared() {
        // Prepare - 100 px down, the spikes stop 12 px above the floor, where the player's head is
        final MovingArea movingArea = MovingArea
            .builder()
            .upperLeft(of(0, 0)).lowerRight(of(COLUMNS - 1, 3))
            .travelPixels(100).build();
        when(levelScene.getMovingArea()).thenReturn(movingArea);
        final MovingAreaRuntime runtime = started();
        runtimeState.setTo(STILL);
        runtimeState.setHurtInvincibilityCounter(1000);
        position.setX(5 * 16 - 4);
        position.setY(176 - 32);

        // Execute
        tickUntilOffset(runtime, 100);

        // Verify
        verify(player, never()).die();
        verify(player, atLeastOnce()).getHurt();
        assertThat(position.getY()).as("Left where it stood, for the low clearance to slide it out").isEqualTo(144);
        assertThat(runtime.isSolidAt(5 * 16 + 4, 144 + 10)).as("The spikes are where its head is").isTrue();
    }

    @Test
    @DisplayName("Flashing but under plain tiles, a player pressed into the floor is crushed")
    void otherwiseThePlayerIsCrushed() {
        // Prepare
        final MovingAreaRuntime runtime = ceiling();
        runtimeState.setTo(STILL);
        runtimeState.setHurtInvincibilityCounter(1000);
        position.setX(40);
        position.setY(176 - 32);

        // Execute
        tickUntilOffset(runtime, 115);

        // Verify
        verify(player, atLeastOnce()).die();
    }

    @Test
    @DisplayName("A player standing on a moving platform rides it")
    void aPlayerRidesTheArea() {
        // Prepare
        when(levelScene.getMovingArea()).thenReturn(platform());
        final MovingAreaRuntime runtime = started();
        runtimeState.setTo(STILL);
        position.setX(4 * 16);
        position.setY(8 * 16 - 32);
        position.snapshotPrevious();

        // Execute
        while (runtime.getOffset() < 3) {
            assertThat(runtime.standOnTop(player)).isTrue();
            position.snapshotPrevious();
            runtime.tick();
        }

        // Verify
        assertThat(position.getY()).isEqualTo(8 * 16 - 32 + 3);
    }

    @Test
    @DisplayName("The limit sound plays at the lowest point only, by default")
    void theSoundPlaysAtTheLowestPoint() {
        // Prepare
        when(levelScene.getMovingArea()).thenReturn(platform());
        final MovingAreaRuntime runtime = started();

        // Execute
        for (int tick = 0; tick < 1200; tick++) {
            runtime.tick();
        }

        // Verify
        verify(soundPlayer, times(2)).play(CANNONBALL);
    }

    private MovingAreaRuntime ceiling() {
        final MovingArea movingArea = MovingArea
            .builder()
            .upperLeft(of(0, 0))
            .lowerRight(of(COLUMNS - 1, 3))
            .build();
        when(levelScene.getMovingArea()).thenReturn(movingArea);
        return started();
    }

    private MovingAreaRuntime started() {
        final MovingAreaRuntime runtime = new MovingAreaRuntime(gameEngine);
        runtime.init();
        return runtime;
    }

    /** Three empty cells of row 8, columns 4 to 6, made solid and moving. */
    private MovingArea platform() {
        for (int column = 4; column <= 6; column++) {
            grid.getObjects()[8][column] = solid;
        }
        return MovingArea.builder().upperLeft(of(4, 8)).lowerRight(of(6, 8)).build();
    }

    private void rising(final double x, final double y) {
        runtimeState.setTo(JUMPING);
        position.setX(x);
        position.setY(y);
        position.setDY(-2);
    }

    private void tickUntilOffset(final MovingAreaRuntime runtime, final int offset) {
        while (runtime.getOffset() < offset) {
            runtime.tick();
        }
    }
}
