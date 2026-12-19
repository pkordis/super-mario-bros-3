package house.x1337.app.smb3.game.player.map;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.hud.InventoryAward;
import house.x1337.app.smb3.game.hud.InventoryItemFlight;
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
import house.x1337.app.smb3.service.InventoryItemService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.stream.Stream;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.ItemType.WARP_WHISTLE;
import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_UP;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.game.hud.InventoryPanel.FLIP_FRAMES;
import static house.x1337.app.smb3.game.player.map.WorldMapPlayer.GRANT_FLASH_FRAMES;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_GRANT_FIRE_FLOWER;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_GRANT_SUPER_LEAF;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_GRANT_SUPER_MUSHROOM;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * On the map the jump key uses the selected power-up under a puff of smoke, and the grant build keys send an item
 * flying into the inventory.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WorldMapPlayerInventoryItemsTest {
    private GameEngine gameEngine;
    private WorldMapRun worldMapRun;
    private WorldMapWalk walk;
    private PlayerInputHandler input;
    private SoundPlayer soundPlayer;
    private InventoryItemService inventoryItemService;
    private InventoryPanel panel;
    private PlayerData playerData;
    private Inventory inventory;
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapPlayer player;

    @BeforeEach
    void prepare() {
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        worldMapRun = mock(WorldMapRun.class);
        walk = mock(WorldMapWalk.class);
        input = mock(PlayerInputHandler.class);
        soundPlayer = mock(SoundPlayer.class);
        inventoryItemService = mock(InventoryItemService.class);
        panel = new InventoryPanel();
        playerData = new PlayerData();
        inventory = playerData.getInventory();
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(InventoryItemService.class))
            .thenReturn(inventoryItemService);
        when(inventoryItemService.isOnboarded(any())).thenReturn(true);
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
        when(input.consumePress(anyString())).thenReturn(false);
        player = new WorldMapPlayer(gameEngine, worldMapRun);
        ReflectionTestUtils.setField(player, "inputHandler", input);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    Stream<Arguments> powerUps() {
        return Stream.of(
            Arguments.of(SUPER_MUSHROOM, NORMAL, POWER_UP),
            Arguments.of(FIRE_FLOWER, FIRE, POWER_UP),
            Arguments.of(SUPER_LEAF, RACCOON, TANOOKI)
        );
    }

    @ParameterizedTest
    @MethodSource("powerUps")
    @DisplayName("The jump key on a power-up plays its sound, gives its power-up at once and takes it out of the bank")
    void usingAPowerUpGivesItsPowerUp(
        final ItemType item,
        final PlayerMode powerUp,
        final SoundEffect sound
    ) {
        // Prepare
        inventory.add(item);
        inventory.add(WARP_WHISTLE);
        openTheInventory();
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        verify(soundPlayer).play(sound);
        verify(worldMapRun).takePowerUp(powerUp);
        assertThat(player.getMode()).isEqualTo(powerUp);
        assertThat(inventory.get(0)).as("The next item moved over").isEqualTo(WARP_WHISTLE);
        assertThat(inventory.get(1)).isNull();
        assertThat(panel.getFlashingSlot()).isZero();
        assertThat(player.getPowerUpPoof()).isNotNull();
    }

    @Test
    @DisplayName("A Super Mushroom used by a Raccoon player makes them Super")
    void aMushroomTakesTheRaccoonBackToSuper() {
        // Prepare
        player.setMode(RACCOON);
        inventory.add(SUPER_MUSHROOM);
        openTheInventory();
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(player.getMode()).isEqualTo(NORMAL);
        verify(worldMapRun).takePowerUp(NORMAL);
    }

    @Test
    @DisplayName("After 20 frames of the puff the inventory flips shut, silently, and the player stays put meanwhile")
    void theInventoryFlipsShutAfterThePuff() {
        // Prepare
        inventory.add(SUPER_LEAF);
        openTheInventory();
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);
        player.updateFrame();
        when(input.consumePress(HANDLER_JUMP)).thenReturn(false);
        boolean openDuringThePuff = true;

        // Execute
        for (int frame = 0; frame < 19; frame++) {
            panel.tick();
            player.updateFrame();
            openDuringThePuff &= panel.isOpen();
        }
        panel.tick();
        player.updateFrame();

        // Verify
        assertThat(openDuringThePuff).isTrue();
        assertThat(panel.isOpen()).isFalse();
        assertThat(panel.isFlipping()).isTrue();
        assertThat(player.getPowerUpPoof()).isNull();
        verify(soundPlayer, never()).play(INVENTORY_FLIP);
        verify(walk, never()).tick(any(), any());
    }

    @Test
    @DisplayName("The jump key on an item that is not a power-up does nothing")
    void anItemThatIsNotAPowerUpIsKept() {
        // Prepare
        inventory.add(WARP_WHISTLE);
        openTheInventory();
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(inventory.get(0)).isEqualTo(WARP_WHISTLE);
        assertThat(player.getPowerUpPoof()).isNull();
        verify(worldMapRun, never()).takePowerUp(any());
    }

    Stream<Arguments> grantKeys() {
        return Stream.of(
            Arguments.of(HANDLER_GRANT_SUPER_MUSHROOM, SUPER_MUSHROOM),
            Arguments.of(HANDLER_GRANT_FIRE_FLOWER, FIRE_FLOWER),
            Arguments.of(HANDLER_GRANT_SUPER_LEAF, SUPER_LEAF)
        );
    }

    @ParameterizedTest
    @MethodSource("grantKeys")
    @DisplayName("A grant key flips the inventory open with its sound and hands its item to the engine to draw")
    void aGrantKeyStartsAGrant(
        final String key,
        final ItemType item
    ) {
        // Prepare
        inventory.add(WARP_WHISTLE);
        when(input.consumePress(key)).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        final InventoryAward grant = player.getGrant();
        assertThat(grant.getItem()).isEqualTo(item);
        assertThat(grant.getSlot()).isEqualTo(1);
        assertThat(panel.isOpen()).isTrue();
        verify(soundPlayer).play(INVENTORY_FLIP);
        verify(gameEngine).setInventoryAward(grant);
    }

    @Test
    @DisplayName("The granted item flies from the middle of the playfield, lands, blinks, then the panel flips shut")
    void theGrantedItemFliesIntoItsSlot() {
        // Prepare
        when(input.consumePress(HANDLER_GRANT_SUPER_LEAF)).thenReturn(true);
        player.updateFrame();
        when(input.consumePress(HANDLER_GRANT_SUPER_LEAF)).thenReturn(false);
        final InventoryAward grant = player.getGrant();
        InventoryItemFlight firstStep = null;
        double firstX = 0;
        double firstY = 0;

        // Execute
        while (!grant.isLanded()) {
            panel.tick();
            player.updateFrame();
            if (firstStep == null && grant.findFlight().isPresent()) {
                firstStep = grant.findFlight().get();
                firstX = firstStep.getX();
                firstY = firstStep.getY();
            }
        }
        final boolean openWhileBlinking = panel.isOpen();
        for (int frame = 1; frame < GRANT_FLASH_FRAMES; frame++) {
            panel.tick();
            player.updateFrame();
        }
        final boolean openAtTheLastBlink = panel.isOpen();
        panel.tick();
        player.updateFrame();

        // Verify
        assertThat(firstY).as("One frame up from the middle of the playfield").isCloseTo(85, within(1e-9));
        assertThat(firstX).isCloseTo(120 + firstStep.getXVelocity(), within(1e-9));
        assertThat(inventory.get(0)).isEqualTo(SUPER_LEAF);
        assertThat(openWhileBlinking).isTrue();
        assertThat(openAtTheLastBlink).isTrue();
        assertThat(panel.isOpen()).isFalse();
        assertThat(player.getGrant()).isNull();
        verify(gameEngine).setInventoryAward(null);
        verify(walk, never()).tick(any(), any());
    }

    @Test
    @DisplayName("No grant while the player walks or is held, with the inventory showing, or for an unonboarded item")
    void aGrantNeedsAFreePlayerAndAnOnboardedItem() {
        // Prepare
        when(input.consumePress(HANDLER_GRANT_SUPER_MUSHROOM)).thenReturn(true);
        when(walk.isMoving()).thenReturn(true);
        player.updateFrame();
        final boolean whileWalking = player.getGrant() != null;
        when(walk.isMoving()).thenReturn(false);
        when(worldMapRun.holdsThePlayer()).thenReturn(true);
        player.updateFrame();
        final boolean whileHeld = player.getGrant() != null;
        when(worldMapRun.holdsThePlayer()).thenReturn(false);
        when(inventoryItemService.isOnboarded(SUPER_MUSHROOM)).thenReturn(false);
        player.updateFrame();
        final boolean unonboarded = player.getGrant() != null;
        when(inventoryItemService.isOnboarded(SUPER_MUSHROOM)).thenReturn(true);
        panel.toggle();

        // Execute
        player.updateFrame();

        // Verify
        assertThat(whileWalking).isFalse();
        assertThat(whileHeld).isFalse();
        assertThat(unonboarded).isFalse();
        assertThat(player.getGrant()).as("With the inventory showing").isNull();
    }

    private void openTheInventory() {
        panel.toggle();
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
        }
    }
}
