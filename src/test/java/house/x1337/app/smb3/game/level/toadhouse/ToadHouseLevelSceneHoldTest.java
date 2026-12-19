package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.PLAYER_HOLD_FRAMES;
import static house.x1337.app.smb3.game.level.toadhouse.ToadMessage.STANDARD;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** While Toad's message holds the player, the player is frozen as well as deaf to the keys. */
class ToadHouseLevelSceneHoldTest {
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final LevelScenePlayer player = mock(LevelScenePlayer.class);
    private final PlayerInputHandler input = mock(PlayerInputHandler.class);
    private final FadingEngine fadingEngine = mock(FadingEngine.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private ToadHouseLevelScene scene;

    @BeforeEach
    void prepare() {
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(mock(SoundPlayer.class));
        when(gameEngine.getFadingEngine()).thenReturn(fadingEngine);
        when(gameEngine.getAllPlayers()).thenReturn(List.of(player));
        when(player.getInputHandler()).thenReturn(input);
        scene = new ToadHouseLevelScene(gameEngine, null);
        ReflectionTestUtils.setField(scene, "message", new ToadMessage(STANDARD));
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The player is frozen from the message's first frame and let go when the hold ends")
    void thePlayerIsFrozenWhileTheMessageHoldsThem() {
        // Execute
        for (int frame = 0; frame < PLAYER_HOLD_FRAMES + 1; frame++) {
            scene.tick();
        }

        // Verify
        final InOrder order = inOrder(player, input);
        order.verify(input, times(PLAYER_HOLD_FRAMES - 1)).holdPlayerInput(true);
        order.verify(input, times(2)).holdPlayerInput(false);
        verify(player, times(PLAYER_HOLD_FRAMES - 1)).setFrozen(true);
        verify(player, times(2)).setFrozen(false);
    }

    @Test
    @DisplayName("A spawned player's walk starts on its first picture, so a walk on the free frame shows it")
    void aSpawnedPlayersWalkStartsOnItsFirstPicture() {
        // Execute
        scene.onPlayerSpawned(player);

        // Verify
        verify(player).startWalkCycle();
    }

    @Test
    @DisplayName("Nothing is frozen while the fade-in runs, so the player's first frame after it still takes the keys")
    void nothingIsFrozenDuringTheFadeIn() {
        // Prepare
        when(fadingEngine.isHaltingGameplay()).thenReturn(true);

        // Execute
        scene.tick();

        // Verify
        verify(player, never()).setFrozen(true);
    }
}
