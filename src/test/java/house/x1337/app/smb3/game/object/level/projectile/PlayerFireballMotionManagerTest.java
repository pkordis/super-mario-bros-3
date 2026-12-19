package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.Node;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.portal.Portal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.function.Consumer;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.texture.image.ColorSpace.sRGB;
import static com.jme3.util.BufferUtils.createByteBuffer;
import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.LEFT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.SUSTAINED;
import static house.x1337.app.smb3.enumeration.SoundEffect.FIREBALL;
import static house.x1337.app.smb3.model.game.player.PlayerRuntimeState.FIREBALL_THROW_POSE_TICKS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** When Fire Mario throws, and how many fireballs he can have at once. */
class PlayerFireballMotionManagerTest {
    private static final int COLUMNS = 64;
    private static final int ROWS = 15;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final PlayerFireballMotionManager manager = new PlayerFireballMotionManager();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        final CameraState cameraState = mock(CameraState.class);
        when(cameraState.getActiveObjectRegion(0)).thenReturn(new AxisAlignedBoundingBox(0, 0, 256, 240));
        @SuppressWarnings("unchecked")
        final ActiveObjectGrid<ActiveLevelObject> objects = mock(ActiveObjectGrid.class);
        when(objects.query(any())).thenReturn(List.of());
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        when(gameEngine.getScreenPixelGrid()).thenReturn(new ScreenPixelGrid());
        when(gameEngine.getAssetManager()).thenReturn(new DesktopAssetManager(true));
        when(gameEngine.getCollisionGrid()).thenReturn(mock(StaticEnvironmentCollisionGrid.class));
        when(gameEngine.getActiveObjectGrid()).thenReturn(objects);

        final PlayerFireballAnimator animator = mock(PlayerFireballAnimator.class);
        final Texture2D texture = new Texture2D(new Image(RGBA8, 8, 16, createByteBuffer(8 * 16 * 4), sRGB));
        when(animator.flightTexture(any(), anyInt())).thenReturn(texture);
        when(animator.poofTexture(any(), anyInt())).thenReturn(texture);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(PlayerFireballAnimator.class)).thenReturn(animator);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A throw puts the fireball in the air with the throw sound and the 11-tick pose")
    void aThrow() {
        // Prepare
        final LevelScenePlayer player = player(FIRE, state -> { });

        // Execute
        requestAndTick(player);

        // Verify
        assertThat(manager.getActiveFireballs()).hasSize(1);
        verify(soundPlayer).play(FIREBALL);
        assertThat(player.getRuntimeState().getFireballThrowCountdown()).isEqualTo(FIREBALL_THROW_POSE_TICKS);
        final PlayerFireball fireball = manager.getActiveFireballs().getFirst();
        assertThat(fireball.getX()).as("Thrown this tick, it has not moved yet").isEqualTo(104);
        assertThat(fireball.isMovingLeft()).as("The player faces left").isTrue();
    }

    @Test
    @DisplayName("At most two fireballs fly at once; a third press does nothing")
    void twoFireballsAtMost() {
        // Prepare
        final LevelScenePlayer player = player(FIRE, state -> { });

        // Execute
        requestAndTick(player);
        requestAndTick(player);
        requestAndTick(player);

        // Verify
        assertThat(manager.getActiveFireballs()).hasSize(2);
        verify(soundPlayer, times(2)).play(FIREBALL);
    }

    @Test
    @DisplayName("A poof keeps its slot until it is over")
    void aPoofKeepsItsSlot() {
        // Prepare
        final LevelScenePlayer player = player(FIRE, state -> { });
        requestAndTick(player);
        requestAndTick(player);
        manager.getActiveFireballs().forEach(PlayerFireball::poof);

        // Execute
        requestAndTick(player);
        final int whilePoofing = manager.getActiveFireballs().size();
        for (int tick = 0; tick < 13; tick++) {
            manager.postCollision();
        }
        requestAndTick(player);

        // Verify
        assertThat(whilePoofing).isEqualTo(2);
        assertThat(manager.getActiveFireballs()).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource(value = Blocker.class)
    @DisplayName("No throw while ducking, kicking or in a pipe")
    void noThrowWhileBusy(final Blocker blocker) {
        // Prepare
        final LevelScenePlayer player = player(FIRE, blocker.state);

        // Execute
        requestAndTick(player);

        // Verify
        assertThat(manager.getActiveFireballs()).isEmpty();
        verify(soundPlayer, never()).play(FIREBALL);
    }

    @Test
    @DisplayName("Only Fire Mario throws")
    void onlyFireMarioThrows() {
        // Prepare
        final LevelScenePlayer player = player(PlayerMode.NORMAL, state -> { });

        // Execute
        requestAndTick(player);

        // Verify
        assertThat(manager.getActiveFireballs()).isEmpty();
    }

    @Test
    @DisplayName("A throw asked for during a halt is dropped")
    void aThrowDuringAHaltIsDropped() {
        // Prepare
        final LevelScenePlayer player = player(FIRE, state -> { });
        player.getRuntimeState().setFireballThrowRequested(true);
        manager.requestThrow(player);

        // Execute
        manager.updateWhileHalted();
        manager.postCollision();

        // Verify
        assertThat(manager.getActiveFireballs()).isEmpty();
    }

    @Test
    @DisplayName("The fireballs freeze while gameplay is halted")
    void fireballsFreezeDuringAHalt() {
        // Prepare
        final LevelScenePlayer player = player(FIRE, state -> { });
        requestAndTick(player);
        final PlayerFireball fireball = manager.getActiveFireballs().getFirst();
        final int x = fireball.getX();

        // Execute
        manager.updateWhileHalted();

        // Verify
        assertThat(fireball.getX()).isEqualTo(x);
    }

    private void requestAndTick(final LevelScenePlayer player) {
        player.getRuntimeState().setFireballThrowRequested(true);
        manager.requestThrow(player);
        manager.postCollision();
    }

    private LevelScenePlayer player(final PlayerMode mode, final Consumer<PlayerRuntimeState> state) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(100);
        position.setY(80);
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        state.accept(runtimeState);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getGameEngine()).thenReturn(gameEngine);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getMode()).thenReturn(mode);
        when(player.getOrientation()).thenReturn(new PlayerOrientation(LEFT, SUSTAINED));
        doCallRealMethod().when(player).canThrowFireball();
        doCallRealMethod().when(player).throwFireball();
        doCallRealMethod().when(player).getSoundPlayer();
        return player;
    }

    enum Blocker {
        DUCKING(PlayerRuntimeState::duck),
        IN_A_PIPE(state -> state.setEnteredPortal(mock(Portal.class))),
        KICKING(state -> state.setKickCountdown(5));

        private final Consumer<PlayerRuntimeState> state;

        Blocker(final Consumer<PlayerRuntimeState> state) {
            this.state = state;
        }
    }
}
