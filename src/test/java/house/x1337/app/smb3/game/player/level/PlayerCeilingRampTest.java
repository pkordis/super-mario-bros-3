package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.collision.SlopeTerrain;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.PlayerMovement.FALLING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A real player against ceiling ramps: in the air a head inside one is pushed down out of it and stops rising, the
 * open part under the underside lets a head through, a ceiling ramp is never a wall, and its top is ground.
 */
@TestInstance(PER_CLASS)
class PlayerCeilingRampTest {
    private static final double TOLERANCE = 1e-9;
    private static final int FEET_Y = 32;
    private static final int LARGE_HEAD_Y = 5;
    private static final int SMALL_HEAD_Y = 18;
    private static final int HEAD_X = 8;

    private final SlopeTerrain ceilingOverAFloor = new SlopeTerrain(
        "####################",
        "####################",
        "####################",
        "####################",
        "####################",
        "####################",
        "####################",
        "####################",
        "........Q...........",
        "....................",
        "....................",
        "####################"
    );

    private final SlopeTerrain lowCeilingRamp = new SlopeTerrain(
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "..........#.........",
        "..........P.........",
        "....................",
        "####################"
    );

    private final SlopeTerrain ceilingRampInTheOpen = new SlopeTerrain(
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "..........Q.........",
        "....................",
        "####################"
    );

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @ParameterizedTest
    @EnumSource(value = PlayerMode.class, names = {"SHRUNK", "NORMAL", "RACCOON"})
    @DisplayName("Rising with its head 2 px into a ceiling ramp, the player is pushed down 2 px and stops rising")
    void aHeadInACeilingRampIsPushedDown(final PlayerMode mode) {
        // Prepare - at the head's column the underside is 4 px down the tile: its lowest solid pixel is at 132
        final int headY = mode == SHRUNK ? SMALL_HEAD_Y : LARGE_HEAD_Y;
        final LevelScenePlayer player = playerIn(ceilingOverAFloor, mode, 8 * TILE_SPRITE_SIZE + 4 - HEAD_X);
        final PlayerPosition position = player.getPosition();
        position.setY(130 - headY);
        position.setDY(-3);
        player.getRuntimeState().setTo(JUMPING);

        // Execute
        grid(player).handleCollision(player, false);

        // Verify
        assertThat(position.getY()).as("The head on the underside").isCloseTo(132 - headY, within(TOLERANCE));
        assertThat(position.getDY()).as("No longer rising").isCloseTo(0, within(TOLERANCE));
        assertThat(player.getRuntimeState().isHitCeiling()).isTrue();
    }

    @Test
    @DisplayName("Under a ceiling ramp's underside, a rising head goes on through the tile's open part")
    void theOpenPartLetsAHeadThrough() {
        // Prepare - the head 1 px below the underside, inside the ceiling ramp's tile
        final LevelScenePlayer player = playerIn(ceilingOverAFloor, NORMAL, 8 * TILE_SPRITE_SIZE + 4 - HEAD_X);
        final PlayerPosition position = player.getPosition();
        position.setY(133 - LARGE_HEAD_Y);
        position.setDY(-3);
        player.getRuntimeState().setTo(JUMPING);

        // Execute
        grid(player).handleCollision(player, false);

        // Verify
        assertThat(position.getY()).isCloseTo(133 - LARGE_HEAD_Y, within(TOLERANCE));
        assertThat(position.getDY()).as("Still rising").isCloseTo(-3, within(TOLERANCE));
        assertThat(player.getRuntimeState().isHitCeiling()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = PlayerMode.class, names = {"SHRUNK", "NORMAL", "RACCOON"})
    @DisplayName("Jumping into a ceiling ramp, the head never goes above its underside, and the player lands again")
    void aJumpIntoACeilingRampIsCappedByIt(final PlayerMode mode) {
        // Prepare - standing under the ceiling ramp, the head under its column 4
        final int headY = mode == SHRUNK ? SMALL_HEAD_Y : LARGE_HEAD_Y;
        final LevelScenePlayer player = playerIn(ceilingOverAFloor, mode, 8 * TILE_SPRITE_SIZE + 4 - HEAD_X);
        final PlayerPosition position = player.getPosition();
        position.setY(11 * TILE_SPRITE_SIZE - FEET_Y);
        position.setDY(-5);
        player.getRuntimeState().setTo(JUMPING);
        boolean hitTheCeiling = false;

        // Execute & Verify
        for (int frame = 0; frame < 60 && (frame == 0 || player.getRuntimeState().isInAir()); frame++) {
            player.updateFrame();
            hitTheCeiling |= player.getRuntimeState().isHitCeiling();
            assertThat((int) Math.floor(position.getY()) + headY)
                .as("Frame %d: the head at or below the underside", frame)
                .isGreaterThanOrEqualTo(132);
        }
        assertThat(hitTheCeiling).as("Struck the ceiling ramp").isTrue();
        assertThat(player.getRuntimeState().isInAir()).as("Landed").isFalse();
        // A landing can sink a pixel into flat ground, which the next frames push back out of
        player.updateFrame();
        player.updateFrame();
        assertThat((int) Math.floor(position.getY()) + FEET_Y).isEqualTo(11 * TILE_SPRITE_SIZE);
    }

    @Test
    @DisplayName("A ceiling ramp in front of a walking player's head is not a wall")
    void aCeilingRampIsNotAWall() {
        // Prepare - the upper in-front probe inside the ceiling ramp's solid part, 1 px into its tile
        final LevelScenePlayer player = playerIn(lowCeilingRamp, NORMAL, 10 * TILE_SPRITE_SIZE + 1 - 14);
        final PlayerPosition position = player.getPosition();
        position.setY(11 * TILE_SPRITE_SIZE - FEET_Y);
        position.setDX(1);

        // Execute
        final boolean hitWall = grid(player).handleCollision(player, false);

        // Verify
        assertThat(hitWall).isFalse();
        assertThat(position.getDX()).as("Not stopped").isCloseTo(1, within(TOLERANCE));
    }

    @Test
    @DisplayName("Falling onto a ceiling ramp's top, the player lands on it as on flat ground")
    void aCeilingRampsTopIsGround() {
        // Prepare - 20 px above the tile's top
        final LevelScenePlayer player = playerIn(ceilingRampInTheOpen, NORMAL, 10 * TILE_SPRITE_SIZE);
        player.getPosition().setY(9 * TILE_SPRITE_SIZE - FEET_Y - 20);
        player.getRuntimeState().setTo(FALLING);

        // Execute
        for (int frame = 0; frame < 30 && player.getRuntimeState().isInAir(); frame++) {
            player.updateFrame();
        }

        // Verify
        assertThat(player.getRuntimeState().isInAir()).as("Landed").isFalse();
        assertThat((int) Math.floor(player.getPosition().getY()) + FEET_Y).isEqualTo(9 * TILE_SPRITE_SIZE);
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private StaticEnvironmentCollisionGrid grid(final LevelScenePlayer player) {
        return player.getGameEngine().getCollisionGrid();
    }

    private LevelScenePlayer playerIn(
        final SlopeTerrain terrain,
        final PlayerMode mode,
        final double x
    ) {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(terrain.columns(), terrain.rowCount()));

        final double levelBottom = terrain.rowCount() * (double) TILE_SPRITE_SIZE;
        final CameraState cameraState = mock(CameraState.class);
        when(cameraState.getPendingRows()).thenReturn(terrain.rowCount());
        when(cameraState.getActiveObjectRegion(anyInt()))
            .thenReturn(new AxisAlignedBoundingBox(0, levelBottom - 192, 640, levelBottom));
        doCallRealMethod().when(cameraState).isBelowVisibleBottom(any());

        final GameEngine gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getCollisionGrid()).thenReturn(terrain.toGrid(gameEngine));

        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(mode);
        player.getRuntimeState().setSpawnSlidePending(false);
        final PlayerPosition position = player.getPosition();
        position.setX(x);
        position.setY(terrain.surfaceYAt((int) x + HEAD_X) - FEET_Y);
        position.snapshotPrevious();
        return player;
    }
}
