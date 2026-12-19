package house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.motion;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.animator.MiniGoombaAnimator;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The mini-goombas that fall past a player take hold, up to four at a time, and the player is told how many cling.
 */
class MiniGoombaMotionManagerTest {
    private static final int PLAYER_X = 100;
    private static final int PLAYER_Y = 64;

    private final MiniGoombaMotionManager manager = new MiniGoombaMotionManager();
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final PoofMotionManager poofMotionManager = mock(PoofMotionManager.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private GameEngine gameEngine;
    private LevelScenePlayer player;

    @BeforeEach
    void prepare() {
        final PlayerPosition position = new PlayerPosition();
        position.setX(PLAYER_X);
        position.setY(PLAYER_Y);
        player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(new PlayerRuntimeState());
        when(player.getVisibility()).thenReturn(FOREGROUND);
        doCallRealMethod().when(player).isCompact();
        when(player.isStarInvincible()).thenAnswer(invocation -> player.getRuntimeState().isStarInvincible());

        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(40, 15));
        final CameraState cameraState = mock(CameraState.class);
        when(cameraState.getActiveObjectRegion(0)).thenReturn(new AxisAlignedBoundingBox(0, 0, 256, 240));
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getLevelFrameCounter()).thenReturn(new LevelFrameCounter());
        when(gameEngine.getAllPlayers()).thenReturn(List.<Player>of(player));

        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == MiniGoombaAnimator.class) {
                return new MiniGoombaAnimator();
            }
            if (type == SoundPlayer.class) {
                return soundPlayer;
            }
            if (type == PoofMotionManager.class) {
                return poofMotionManager;
            }
            return mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("One that falls past the player takes hold and the player is told it clings")
    void aFallingOneTakesHold() {
        // Prepare
        manager.getActiveInstances().add(miniGoombaAt(PLAYER_X, PLAYER_Y + 4));

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances().getFirst().isClinging()).as("Clinging").isTrue();
        assertThat(player.getRuntimeState().getMiniGoombasClinging()).as("Told to the player").isEqualTo(1);
    }

    @Test
    @DisplayName("One that is nowhere near the player carries on falling")
    void aDistantOneCarriesOnFalling() {
        // Prepare
        manager.getActiveInstances().add(miniGoombaAt(PLAYER_X + 80, PLAYER_Y));

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances().getFirst().isFalling()).isTrue();
        assertThat(player.getRuntimeState().getMiniGoombasClinging()).isZero();
    }

    @Test
    @DisplayName("No more than four cling to a player: the fifth falls through")
    void noMoreThanFourCling() {
        // Prepare
        for (int index = 0; index < 5; index++) {
            manager.getActiveInstances().add(miniGoombaAt(PLAYER_X, PLAYER_Y + 4));
        }

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances().stream().filter(MiniGoomba::isClinging).count())
            .as("Clinging")
            .isEqualTo(4);
        assertThat(manager.getActiveInstances().stream().filter(MiniGoomba::isFalling).count())
            .as("Still falling")
            .isEqualTo(1);
        assertThat(player.getRuntimeState().getMiniGoombasClinging()).isEqualTo(4);
    }

    @Test
    @DisplayName("A star-invincible player turns one it meets into a puff, with the kick sound, and nothing clings")
    void aStarPlayerDestroysIt() {
        // Prepare
        player.getRuntimeState().startStarInvincibility();
        manager.getActiveInstances().add(miniGoombaAt(PLAYER_X, PLAYER_Y + 4));

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances()).as("Gone").isEmpty();
        assertThat(player.getRuntimeState().getMiniGoombasClinging()).isZero();
        verify(soundPlayer).play(SoundEffect.KOOPA_SHELL);
        verify(poofMotionManager).spawnStruckProjectilePuff(eq(gameEngine), any());
    }

    @Test
    @DisplayName("Ones clinging fall off when the player becomes star-invincible")
    void aStarShakesThemOff() {
        // Prepare
        manager.getActiveInstances().add(miniGoombaAt(PLAYER_X, PLAYER_Y + 4));
        manager.update();
        player.getRuntimeState().startStarInvincibility();

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances().getFirst().isDead()).as("Thrown off").isTrue();
        assertThat(player.getRuntimeState().getMiniGoombasClinging()).isZero();
    }

    @Test
    @DisplayName("Ones that fall out of the level are removed")
    void oneThatFallsOutOfTheLevelIsRemoved() {
        // Prepare
        manager.getActiveInstances().add(miniGoombaAt(PLAYER_X + 80, 600));

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances()).isEmpty();
    }

    @Test
    @DisplayName("Resetting the level drops them all and tells the player none cling")
    void resettingDropsThemAll() {
        // Prepare
        manager.getActiveInstances().add(miniGoombaAt(PLAYER_X, PLAYER_Y + 4));
        manager.update();

        // Execute
        manager.reset();

        // Verify
        assertThat(manager.getActiveInstances()).isEmpty();
        assertThat(player.getRuntimeState().getMiniGoombasClinging()).isZero();
    }

    private MiniGoomba miniGoombaAt(final int x, final int y) {
        final MiniGoomba miniGoomba = new MiniGoomba(gameEngine);
        miniGoomba.setPosition(new PixelPosition(x, y));
        return miniGoomba;
    }
}
