package house.x1337.app.smb3.game.player.map;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.hud.InventoryPanel;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.run.WorldMapIntro;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.map.run.WorldMapWalk;
import house.x1337.app.smb3.game.player.Inventory;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;
import static house.x1337.app.smb3.enumeration.SoundEffect.MOVE_CURSOR;
import static house.x1337.app.smb3.game.hud.InventoryPanel.FLIP_FRAMES;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_DOWN;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RIGHT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * On the map the run key flips the inventory over while the player stands, up and down change its bank, and left and
 * right move the selection.
 */
class WorldMapPlayerInventoryTest {
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final WorldMapRun worldMapRun = mock(WorldMapRun.class);
    private final WorldMapWalk walk = mock(WorldMapWalk.class);
    private final PlayerInputHandler input = mock(PlayerInputHandler.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final InventoryPanel panel = new InventoryPanel();
    private final PlayerData playerData = new PlayerData();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapPlayer player;

    @BeforeEach
    void prepare() {
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        when(gameEngine.getFadingEngine()).thenReturn(new FadingEngine());
        when(gameEngine.getInventoryPanel()).thenReturn(panel);
        when(gameEngine.getPlayerData()).thenReturn(playerData);
        when(worldMapRun.getWalk()).thenReturn(walk);
        when(worldMapRun.getIntro()).thenReturn(new WorldMapIntro());
        when(walk.getCoordinates()).thenReturn(of(0, 0));
        when(gameEngine.getScreenPixelGrid()).thenReturn(mock(ScreenPixelGrid.class));
        final WorldMap worldMap = mock(WorldMap.class);
        when(worldMap.getDimensions()).thenReturn(new WorldMapDimensions(64, 9));
        when(worldMapRun.getWorldMap()).thenReturn(worldMap);
        player = new WorldMapPlayer(gameEngine, worldMapRun);
        ReflectionTestUtils.setField(player, "inputHandler", input);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The run key flips the inventory open with its sound, and the player does not walk while it shows")
    void theRunKeyFlipsTheInventoryOpen() {
        // Prepare
        when(input.consumePress(HANDLER_RUN)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(panel.isOpen()).isTrue();
        verify(soundPlayer).play(INVENTORY_FLIP);
        verify(walk, never()).tick(any(), any());
    }

    @Test
    @DisplayName("Down moves to the next bank with items, with a blip")
    void downChangesTheBank() {
        // Prepare
        final Inventory inventory = playerData.getInventory();
        for (int slot = 0; slot < Inventory.BANK_SIZE + 1; slot++) {
            inventory.add(SUPER_MUSHROOM);
        }
        panel.toggle();
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
        }
        when(input.consumePress(anyString())).thenReturn(false);
        when(input.consumePress(HANDLER_DOWN)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(panel.getBank()).isEqualTo(1);
        verify(soundPlayer).play(MOVE_CURSOR);
    }

    @Test
    @DisplayName("Right moves the selection to the next item, with a blip")
    void rightMovesTheSelection() {
        // Prepare
        playerData.getInventory().add(SUPER_MUSHROOM);
        playerData.getInventory().add(SUPER_MUSHROOM);
        panel.toggle();
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
        }
        when(input.consumePress(anyString())).thenReturn(false);
        when(input.consumePress(HANDLER_RIGHT)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(panel.getSelectedSlot()).isEqualTo(1);
        verify(soundPlayer).play(MOVE_CURSOR);
        verify(walk, never()).tick(any(), any());
    }

    @Test
    @DisplayName("A walking player cannot flip the inventory")
    void aWalkingPlayerCannotFlip() {
        // Prepare
        when(walk.isMoving()).thenReturn(true);
        when(input.consumePress(HANDLER_RUN)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(panel.isShowing()).isFalse();
    }
}
