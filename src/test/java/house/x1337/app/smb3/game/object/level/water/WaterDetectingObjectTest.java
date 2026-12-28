package house.x1337.app.smb3.game.object.level.water;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.effect.SplashMotionManager;
import house.x1337.app.smb3.game.object.level.effect.WaterBubbleMotionManager;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.concurrent.atomic.AtomicReference;

import static house.x1337.app.smb3.enumeration.WaterProbe.OPEN;
import static house.x1337.app.smb3.enumeration.WaterProbe.WATER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** An object in water: its slower fall and rise, its halved step and its splash. */
class WaterDetectingObjectTest {
    private final WaterContact contact = new WaterContact();
    private final AtomicReference<FixedPointVelocity> velocity = new AtomicReference<>();
    private final StaticEnvironmentCollisionGrid grid = mock(StaticEnvironmentCollisionGrid.class);
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final SplashMotionManager splashes = mock(SplashMotionManager.class);
    private final WaterBubbleMotionManager bubbles = mock(WaterBubbleMotionManager.class);
    private final WaterDetectingObject object = mock(WaterDetectingObject.class);
    private MockedStatic<StaticBeanFactory> beans;

    @BeforeEach
    void prepare() {
        when(object.getWaterContact()).thenReturn(contact);
        when(object.getPosition()).thenReturn(new PixelPosition(40, 100));
        when(object.getBounds()).thenReturn(new AxisAlignedBoundingBox(40, 100, 56, 116));
        when(object.getCollisionGrid()).thenReturn(grid);
        when(object.getGameEngine()).thenReturn(gameEngine);
        when(object.getVelocity()).thenAnswer(invocation -> velocity.get());
        doAnswer(invocation -> {
            velocity.set(invocation.getArgument(0));
            return null;
        }).when(object).setVelocity(any());
        final CameraState cameraState = mock(CameraState.class);
        when(cameraState.getActiveObjectRegion(anyInt())).thenReturn(new AxisAlignedBoundingBox(0, 0, 256, 192));
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        doCallRealMethod().when(object).isInWater();
        doCallRealMethod().when(object).detectWater();
        doCallRealMethod().when(object).fallingThroughWater(any(), anyInt(), anyInt());
        doCallRealMethod().when(object).stepThroughWater(any());
        beans = mockStatic(StaticBeanFactory.class);
        beans.when(() -> StaticBeanFactory.getBean(SplashMotionManager.class)).thenReturn(splashes);
        beans.when(() -> StaticBeanFactory.getBean(WaterBubbleMotionManager.class)).thenReturn(bubbles);
    }

    @AfterEach
    void release() {
        beans.close();
    }

    @Test
    @DisplayName("Out of water gravity is the object's own; in water it is a sixteenth, up to 1 px a tick")
    void gravity() {
        // Prepare
        final FixedPointVelocity falling = new FixedPointVelocity(8, 15);

        // Execute
        final FixedPointVelocity inTheAir = object.fallingThroughWater(falling, 3, 64);
        contact.update(WATER);
        final FixedPointVelocity inWater = object.fallingThroughWater(falling, 3, 64);
        final FixedPointVelocity fullSpeed = object.fallingThroughWater(falling.withY(40), 3, 64);
        final FixedPointVelocity rising = object.fallingThroughWater(falling.withY(-64), 3, 64);

        // Verify
        assertThat(inTheAir.y()).isEqualTo(18);
        assertThat(inWater.y()).isEqualTo(16);
        assertThat(fullSpeed.y()).isEqualTo(16);
        assertThat(rising.y()).as("The rise is held to 1.5 px a tick").isEqualTo(-23);
    }

    @Test
    @DisplayName("A step that is not a walk covers half the ground in water")
    void halfStep() {
        // Prepare
        contact.update(WATER);

        // Execute & Verify
        assertThat(object.stepThroughWater(new FixedPointVelocity(48, 5)).x()).isEqualTo(24);
        assertThat(object.stepThroughWater(new FixedPointVelocity(-48, 5)).x()).isEqualTo(-24);
    }

    @Test
    @DisplayName("Falling in stops the fall, splashes on the surface and throws up a bubble")
    void fallingIn() {
        // Prepare
        velocity.set(new FixedPointVelocity(16, 40));
        when(grid.probeWater(48.0, 104.0)).thenReturn(WATER);

        // Execute
        object.detectWater();

        // Verify
        assertThat(object.isInWater()).isTrue();
        assertThat(velocity.get()).isEqualTo(new FixedPointVelocity(16, 0));
        verify(splashes).splashObjectInWater(gameEngine, 40.0, 100.0);
        verify(bubbles).spawnObjectBubble(gameEngine, 44, 106);
    }

    @Test
    @DisplayName("Rising out splashes too, keeps the rise and throws up no bubble")
    void risingOut() {
        // Prepare
        contact.update(WATER);
        velocity.set(new FixedPointVelocity(0, -20));
        when(grid.probeWater(48.0, 104.0)).thenReturn(OPEN);

        // Execute
        object.detectWater();

        // Verify
        assertThat(object.isInWater()).isFalse();
        assertThat(velocity.get().y()).isEqualTo(-20);
        verify(splashes).splashObjectInWater(gameEngine, 40.0, 100.0);
        verify(bubbles, never()).spawnObjectBubble(any(), anyInt(), anyInt());
    }
}
