package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.WaterProbe;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.object.level.effect.SplashMotionManager;
import house.x1337.app.smb3.game.object.level.effect.WaterBubbleMotionManager;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.enumeration.PlayerMovement.FALLING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SWIMMING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.LEFT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.DOWN;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.SUSTAINED;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.UP;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.WaterProbe.OPEN;
import static house.x1337.app.smb3.enumeration.WaterProbe.SOLID;
import static house.x1337.app.smb3.enumeration.WaterProbe.WATER;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEFT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RIGHT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_UP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The player going in and out of water, swimming in it, splashing and breathing out bubbles. */
class PlayerSwimmingTest {
    private static final double TOLERANCE = 1e-9;
    private static final int HEAD = 10;
    private static final double X = 100;
    private static final double Y = 300;

    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private final PlayerOrientation orientation = new PlayerOrientation(LEFT, SUSTAINED);
    private final LevelFrameCounter frameCounter = new LevelFrameCounter();
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final StaticEnvironmentCollisionGrid grid = mock(StaticEnvironmentCollisionGrid.class);
    private final PlayerInputHandler input = mock(PlayerInputHandler.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final SplashMotionManager splashes = mock(SplashMotionManager.class);
    private final WaterBubbleMotionManager bubbles = mock(WaterBubbleMotionManager.class);
    private final LevelScenePlayerSwimCapable player = mock(LevelScenePlayerSwimCapable.class);
    private MockedStatic<StaticBeanFactory> beans;

    @BeforeEach
    void prepare() {
        position.setX(X);
        position.setY(Y);
        final CameraState cameraState = mock(CameraState.class);
        when(cameraState.getActiveObjectRegion(anyInt())).thenReturn(new AxisAlignedBoundingBox(0, 240, 256, 432));
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getLevelFrameCounter()).thenReturn(frameCounter);
        when(player.getGameEngine()).thenReturn(gameEngine);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getOrientation()).thenReturn(orientation);
        when(player.getSoundPlayer()).thenReturn(soundPlayer);
        doCallRealMethod().when(player).updateWaterState(any(), any(), anyInt());
        doCallRealMethod().when(player).handleSwimVerticalMovement(any());
        doCallRealMethod().when(player).trackVerticalOrientation();
        doCallRealMethod().when(player).handleUnderwaterHorizontalMovement(any());
        doCallRealMethod().when(player).breatheOut(any());
        doCallRealMethod().when(player).applyWaterRestrictions();
        beans = mockStatic(StaticBeanFactory.class);
        beans.when(() -> StaticBeanFactory.getBean(SplashMotionManager.class)).thenReturn(splashes);
        beans.when(() -> StaticBeanFactory.getBean(WaterBubbleMotionManager.class)).thenReturn(bubbles);
    }

    @AfterEach
    void release() {
        beans.close();
    }

    @Test
    @DisplayName("Falling into water stops the player at the surface with a splash and three bubbles")
    void fallingInStopsAtTheSurface() {
        // Prepare
        runtimeState.setTo(FALLING);
        position.setDX(1.0);
        position.setDY(2.5);
        probes(WATER, OPEN);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isTrue();
        assertThat(position.getDX()).as("Airborne, the speed goes too").isZero();
        assertThat(position.getDY()).isZero();
        verify(splashes).splashPlayerInWater(gameEngine, X, Y);
        verify(bubbles).spawnPlayerBubbleIn(gameEngine, 2, 111, 319);
        verify(bubbles).spawnPlayerBubbleIn(gameEngine, 1, 104, 322);
        verify(bubbles).spawnPlayerBubbleIn(gameEngine, 0, 100, 316);
    }

    @Test
    @DisplayName("Low on the screen going into water does nothing more")
    void noSplashLowOnTheScreen() {
        // Prepare
        runtimeState.setTo(FALLING);
        position.setY(240 + 184);
        position.setDY(2.5);
        probes(WATER, OPEN);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isTrue();
        assertThat(position.getDY()).isCloseTo(2.5, within(TOLERANCE));
        verify(splashes, never()).splashPlayerInWater(any(), anyDouble(), anyDouble());
    }

    @Test
    @DisplayName("Right after a block bump or a pipe the splash is not shown, but the fall still stops")
    void aDisabledSplash() {
        // Prepare
        runtimeState.setTo(FALLING);
        runtimeState.setSplashDisabledCountdown(3);
        position.setDY(2.5);
        probes(WATER, OPEN);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        verify(splashes, never()).splashPlayerInWater(any(), anyDouble(), anyDouble());
        assertThat(position.getDY()).isZero();
    }

    @Test
    @DisplayName("Walking up out of a pool, once the head leaves the water, takes the player out of it")
    void walkingOutOfAPool() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(STILL);
        probes(OPEN, SOLID);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isFalse();
        verify(splashes).splashPlayerInWater(gameEngine, X, Y);
    }

    @Test
    @DisplayName("At the surface a swimmer only bobs: the rise is held back and the stroke is dropped")
    void bobbingAtTheSurface() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(SWIMMING);
        position.setDY(-2.0);
        frameCounter.tick();
        probes(OPEN, WATER);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isTrue();
        assertThat(position.getDY()).isCloseTo(-0.75, within(TOLERANCE));
        verify(input).consumePress(HANDLER_JUMP);
    }

    @Test
    @DisplayName("Holding Up and the jump key at the surface leaps out of the water")
    void leapingOut() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(SWIMMING);
        position.setDY(-0.5);
        when(input.isActive(HANDLER_UP)).thenReturn(true);
        when(input.isActive(HANDLER_JUMP)).thenReturn(true);
        probes(OPEN, WATER);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isFalse();
        assertThat(position.getDY()).isCloseTo(-3.25, within(TOLERANCE));
    }

    @Test
    @DisplayName("A swimmer not rising leaves the water once the feet are out of it too")
    void sinkingOutOfTheWater() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(SWIMMING);
        position.setDY(0.5);
        probes(OPEN, OPEN);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isFalse();
    }

    @Test
    @DisplayName("A swimmer with the head in solid ground stays in the water")
    void aSolidHeadKeepsTheSwimmerIn() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(SWIMMING);
        position.setDY(0.5);
        probes(SOLID, WATER);

        // Execute
        player.updateWaterState(grid, input, HEAD);

        // Verify
        assertThat(runtimeState.isInWater()).isTrue();
        verify(splashes, never()).splashPlayerInWater(any(), anyDouble(), anyDouble());
    }

    @Test
    @DisplayName("A stroke from the pool floor lifts the player at 2 px a tick, with the swim sound")
    void aStrokeFromTheFloor() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(STILL);
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);

        // Execute
        player.handleSwimVerticalMovement(input);

        // Verify
        assertThat(runtimeState.getMovement()).isEqualTo(SWIMMING);
        assertThat(runtimeState.isSwimStroked()).isTrue();
        assertThat(position.getDY()).as("-2, then slowed by a sixteenth").isCloseTo(-2.0 + 1 / 16.0, within(TOLERANCE));
        verify(soundPlayer).play(ENEMY_STOMP);
    }

    @Test
    @DisplayName("A stroke while sinking at full speed only stops the sinking")
    void aStrokeWhileSinking() {
        // Prepare
        runtimeState.setTo(SWIMMING);
        position.setDY(2.0);
        frameCounter.tick();
        frameCounter.tick();
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);

        // Execute
        player.handleSwimVerticalMovement(input);

        // Verify
        assertThat(position.getDY()).as("Tick 2 adds no sink").isZero();
    }

    @Test
    @DisplayName("A swimmer sinks a sixteenth faster on two ticks of four, up to 2 px a tick")
    void sinking() {
        // Prepare
        runtimeState.setTo(SWIMMING);
        position.setDY(1.0);

        // Execute
        for (int tick = 0; tick < 8; tick++) {
            player.handleSwimVerticalMovement(input);
            frameCounter.tick();
        }

        // Verify
        assertThat(position.getDY()).isCloseTo(1.0 + 4 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A stroke turns the swimmer up, so the collision pass strikes what the head rises into")
    void aStrokeFacesUp() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(STILL);
        orientation.setVertical(DOWN);
        when(input.consumePress(HANDLER_JUMP)).thenReturn(true);

        // Execute
        player.handleSwimVerticalMovement(input);

        // Verify
        assertThat(orientation.getVertical()).isEqualTo(UP);
    }

    @Test
    @DisplayName("A sinking swimmer faces down")
    void aSinkingSwimmerFacesDown() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(SWIMMING);
        orientation.setVertical(UP);
        position.setDY(0.5);

        // Execute
        player.handleSwimVerticalMovement(input);

        // Verify
        assertThat(orientation.getVertical()).isEqualTo(DOWN);
    }

    @Test
    @DisplayName("A player on the pool floor faces neither up nor down")
    void onThePoolFloorTheOrientationIsSustained() {
        // Prepare
        runtimeState.setInWater(true);
        runtimeState.setTo(STILL);
        orientation.setVertical(UP);

        // Execute
        player.handleSwimVerticalMovement(input);

        // Verify
        assertThat(orientation.getVertical()).isEqualTo(SUSTAINED);
    }

    @Test
    @DisplayName("Swimming, the player speeds up by 3/256 a tick up to 1.5 px a tick; the run key does nothing")
    void swimmingSideways() {
        // Prepare
        runtimeState.setTo(SWIMMING);
        position.setDX(1.48);
        when(input.isActive(HANDLER_RIGHT)).thenReturn(true);

        // Execute
        player.handleUnderwaterHorizontalMovement(input);
        final double first = position.getDX();
        player.handleUnderwaterHorizontalMovement(input);

        // Verify
        assertThat(first).isCloseTo(1.48 + 3 / 256.0, within(TOLERANCE));
        assertThat(position.getDX()).isCloseTo(1.5, within(TOLERANCE));
        assertThat(orientation.getHorizontal()).isEqualTo(RIGHT);
    }

    @Test
    @DisplayName("On the pool floor the player walks at most 0.5 px a tick, and a swimmer drifts to a stop")
    void floorAndDrift() {
        // Prepare
        runtimeState.setTo(STILL);
        position.setDX(1.0);
        when(input.isActive(HANDLER_LEFT)).thenReturn(false);
        when(input.isActive(HANDLER_RIGHT)).thenReturn(true);

        // Execute
        player.handleUnderwaterHorizontalMovement(input);
        final double onTheFloor = position.getDX();
        when(input.isActive(HANDLER_RIGHT)).thenReturn(false);
        runtimeState.setTo(SWIMMING);
        position.setDX(0.5);
        player.handleUnderwaterHorizontalMovement(input);

        // Verify
        assertThat(onTheFloor).as("Above the floor's top speed, friction takes it down").isCloseTo(
            1.0 - 13 / 256.0,
            within(TOLERANCE)
        );
        assertThat(position.getDX()).isCloseTo(0.5 - 2 / 256.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A bubble is breathed out every 128 ticks, or every 64 while swimming, from the mouth")
    void breathing() {
        // Prepare
        for (int tick = 0; tick < 64; tick++) {
            frameCounter.tick();
        }

        // Execute
        player.breatheOut(input);
        when(input.isActive(HANDLER_JUMP)).thenReturn(true);
        orientation.setHorizontal(RIGHT);
        player.breatheOut(input);

        // Verify
        verify(bubbles).spawnPlayerBubble(gameEngine, 111, 304);
        verify(bubbles, never()).spawnPlayerBubble(gameEngine, 100, 304);
    }

    @Test
    @DisplayName("Water resets the kill chain and calls off the star's somersault")
    void waterRestrictions() {
        // Prepare
        runtimeState.setKillTally(3);
        runtimeState.setAirFlipping(true);

        // Execute
        player.applyWaterRestrictions();

        // Verify
        assertThat(runtimeState.getKillTally()).isZero();
        assertThat(runtimeState.isAirFlipping()).isFalse();
    }

    private void probes(final WaterProbe head, final WaterProbe feet) {
        when(grid.probeWater(eq(X + 8), eq(Y + HEAD))).thenReturn(head);
        when(grid.probeWater(eq(X + 8), eq(Y + 32))).thenReturn(feet);
        when(grid.probeWater(eq(X + 8), eq(240 + 184 + (double) HEAD))).thenReturn(head);
    }
}
