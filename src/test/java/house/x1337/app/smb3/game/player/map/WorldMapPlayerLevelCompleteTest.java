package house.x1337.app.smb3.game.player.map;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.hud.InventoryPanel;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.run.WorldMapIntro;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.map.run.WorldMapWalk;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.model.event.WorldMapLevelCompletionRequestedEvent;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEVEL_COMPLETE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** On the map the level-complete key asks to clear the uncleared Level the player stands on. */
class WorldMapPlayerLevelCompleteTest {
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final WorldMapRun worldMapRun = mock(WorldMapRun.class);
    private final WorldMapWalk walk = mock(WorldMapWalk.class);
    private final PlayerInputHandler input = mock(PlayerInputHandler.class);
    private final Level level = Level.builder().id("level-1").anchor(TILE).cell(of(2, 2)).levelSceneId("s").build();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapPlayer player;

    @BeforeEach
    void prepare() {
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(mock(SoundPlayer.class));
        when(gameEngine.getFadingEngine()).thenReturn(new FadingEngine());
        when(gameEngine.getInventoryPanel()).thenReturn(new InventoryPanel());
        when(gameEngine.getPlayerData()).thenReturn(new PlayerData());
        when(gameEngine.getScreenPixelGrid()).thenReturn(mock(ScreenPixelGrid.class));
        when(worldMapRun.getWalk()).thenReturn(walk);
        when(worldMapRun.getIntro()).thenReturn(new WorldMapIntro());
        when(worldMapRun.findLevelAt(of(2, 2))).thenReturn(Optional.of(level));
        when(worldMapRun.findBrotherLevelMet()).thenReturn(Optional.empty());
        when(walk.getCoordinates()).thenReturn(of(32, 32));
        when(walk.cell()).thenReturn(of(2, 2));
        when(walk.tick(any(), any())).thenReturn(Optional.empty());
        final WorldMap worldMap = mock(WorldMap.class);
        when(worldMap.getDimensions()).thenReturn(new WorldMapDimensions(8, 5));
        when(worldMapRun.getWorldMap()).thenReturn(worldMap);
        when(input.consumePress(HANDLER_LEVEL_COMPLETE)).thenReturn(true);
        player = new WorldMapPlayer(gameEngine, worldMapRun);
        ReflectionTestUtils.setField(player, "inputHandler", input);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The key on an uncleared Level asks to complete it")
    void theKeyAsksToCompleteTheLevel() {
        // Execute
        player.updateFrame();

        // Verify
        verify(gameEngine).publish(new WorldMapLevelCompletionRequestedEvent(level));
    }

    @Test
    @DisplayName("The key on a cleared Level does nothing")
    void aClearedLevelIsLeftAlone() {
        // Prepare
        when(worldMapRun.isCleared(level)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        verify(gameEngine, never()).publish(any(WorldMapLevelCompletionRequestedEvent.class));
    }

    @Test
    @DisplayName("The key does nothing while the player walks or the map holds the player")
    void aMovingOrHeldPlayerCannotComplete() {
        // Prepare
        when(walk.isMoving()).thenReturn(true);

        // Execute
        player.updateFrame();
        when(walk.isMoving()).thenReturn(false);
        when(worldMapRun.holdsThePlayer()).thenReturn(true);
        player.updateFrame();

        // Verify
        verify(gameEngine, never()).publish(any(WorldMapLevelCompletionRequestedEvent.class));
    }
}
