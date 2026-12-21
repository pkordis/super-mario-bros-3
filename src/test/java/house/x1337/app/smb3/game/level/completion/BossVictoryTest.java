package house.x1337.app.smb3.game.level.completion;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.PlayerTimer;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.LevelMusic;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.event.BossVictoryEvent;
import house.x1337.app.smb3.model.event.LevelCompletedEvent;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static house.x1337.app.smb3.enumeration.SoundEffect.CASINO_BEEP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Taking a beaten boss's ball holds the player and plays the jingle; once it is over the time turns into score, and
 * 64 ticks after that the level is completed.
 */
class BossVictoryTest {
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final LevelScenePlayer player = mock(LevelScenePlayer.class);
    private final PlayerData playerData = mock(PlayerData.class);
    private final PlayerTimer timer = mock(PlayerTimer.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final LevelMusic levelMusic = mock(LevelMusic.class);
    private final AtomicInteger time = new AtomicInteger(25);
    private final List<Object> published = new ArrayList<>();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(LevelMusic.class)).thenReturn(levelMusic);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        doAnswer(invocation -> published.add(invocation.getArgument(0))).when(gameEngine).publish(any());
        when(player.getPosition()).thenReturn(new PlayerPosition());
        when(player.getPlayerData()).thenReturn(playerData);
        when(playerData.getPlayerTimer()).thenReturn(timer);
        when(timer.getTime()).thenAnswer(invocation -> time.get());
        doAnswer(invocation -> time.addAndGet(-invocation.<Integer>getArgument(0))).when(timer).takeOff(anyInt());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The jingle first, then the time bonus, then 64 ticks, then the level is completed")
    void theVictory() {
        // Prepare
        when(levelMusic.isJinglePlaying()).thenReturn(true);
        final BossVictory victory = new BossVictory(gameEngine, player);

        // Execute & Verify
        victory.tick();
        assertThat(time.get()).as("Waits for the jingle").isEqualTo(25);
        when(levelMusic.isJinglePlaying()).thenReturn(false);
        for (int tick = 0; tick < 7; tick++) {
            victory.tick();
        }
        assertThat(time.get()).as("Two tens, then five units").isZero();
        verify(soundPlayer, times(7)).play(CASINO_BEEP);
        victory.tick();
        for (int tick = 0; tick < BossVictory.PAUSE_TICKS - 1; tick++) {
            victory.tick();
        }
        assertThat(victory.isCompleted()).isFalse();
        victory.tick();
        assertThat(victory.isCompleted()).isTrue();
        assertThat(published).hasAtLeastOneElementOfType(BossVictoryEvent.class)
            .hasAtLeastOneElementOfType(LevelCompletedEvent.class);
        verify(player).standStill();
    }
}