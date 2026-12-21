package house.x1337.app.smb3.game.object.level.spike;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.WALL_SPIKE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.player.PlayerRuntimeState.STAR_INVINCIBILITY_COUNT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A Wall Spike is solid and hurts the player on every side, unless the star protects them. */
class WallSpikeLevelObjectTest {
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final WallSpikeLevelObject spike = new WallSpikeLevelObject(gameEngine, null, of(3, 4));

    @Test
    @DisplayName("A Wall Spike is a solid tile")
    void aWallSpikeIsSolid() {
        // Execute & Verify
        assertThat(spike.getType()).isEqualTo(WALL_SPIKE);
        assertThat(spike.isCollidable()).isTrue();
        assertThat(spike.isOneWayPlatform()).isFalse();
    }

    @Test
    @DisplayName("Standing on a Wall Spike, striking it with the head or running into its side hurts")
    void everyContactHurts() {
        // Prepare
        final LevelScenePlayer player = mock(LevelScenePlayer.class);

        // Execute
        spike.onCollisionFromAbove(player);
        spike.onCollisionFromBelow(player);
        final boolean reacted = spike.onCollisionFromTheSide(player);

        // Verify
        verify(player, times(3)).getHurt();
        assertThat(reacted).as("The other side probe still strikes its own tile").isFalse();
    }

    @Test
    @DisplayName("The spike shrinks a Super player, and leaves a player under the star alone")
    void theStarProtects() {
        // Prepare
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(16, 12));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(mock(CameraState.class));
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        final SoundPlayer soundPlayer = mock(SoundPlayer.class);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        try (MockedStatic<StaticBeanFactory> ignored = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == SoundPlayer.class) {
                return soundPlayer;
            }
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        })) {
            final LevelScenePlayer plain = new LevelScenePlayer(gameEngine, new PlayerData());
            plain.setMode(NORMAL);
            final LevelScenePlayer starred = new LevelScenePlayer(gameEngine, new PlayerData());
            starred.setMode(NORMAL);
            starred.getRuntimeState().setStarInvincibilityCounter(STAR_INVINCIBILITY_COUNT);

            // Execute
            spike.onCollisionFromAbove(plain);
            spike.onCollisionFromAbove(starred);

            // Verify
            assertThat(plain.getRuntimeState().getQueuedMode()).isEqualTo(SHRUNK);
            assertThat(starred.getRuntimeState().getQueuedMode()).isNull();
        }
    }
}
