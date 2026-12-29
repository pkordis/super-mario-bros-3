package house.x1337.app.smb3.game.object.level.lava;

import com.jme3.scene.Geometry;
import com.jme3.texture.Image;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.Arrays;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The lava's surface bubbles through its four pictures, halted gameplay included, and stands still on its own picture
 * under a P-Switch.
 */
class LavaAnimatorTest {
    private static final int[] BUBBLING = {1};
    private static final int[] STILL = {2};
    private static final int FRAMES = 4;
    private static final int TICKS_PER_FRAME = 8;
    private static final int TILE_PIXELS = 256;

    @Test
    @DisplayName("Under a P-Switch the surface shows its still picture, otherwise its bubbling frames")
    void aPowerSwitchStillsTheSurface() throws ReflectiveOperationException {
        // Prepare
        final PowerSwitchTimeWindow window = mock(PowerSwitchTimeWindow.class);
        final LavaAnimator animator;
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(PowerSwitchTimeWindow.class)).thenReturn(window);
            animator = new LavaAnimator();
        }
        final AnimationImageResource frames = mock(AnimationImageResource.class);
        when(frames.getFrameRgbData(0)).thenReturn(BUBBLING);
        final ImageResource still = mock(ImageResource.class);
        when(still.getRgbData()).thenReturn(STILL);
        inject(animator, "animationFrames", frames);
        inject(animator, "stillFrame", still);

        // Execute
        final int[] bubbling = animator.getCurrentFramePixels(lava());
        when(window.isActive()).thenReturn(true);
        final int[] stillPicture = animator.getCurrentFramePixels(lava());

        // Verify
        assertThat(bubbling).isEqualTo(BUBBLING);
        assertThat(stillPicture).isEqualTo(STILL);
    }

    @Test
    @DisplayName("The surface keeps bubbling while gameplay is halted")
    void theSurfaceBubblesWhileHalted() throws ReflectiveOperationException {
        // Prepare
        final LavaAnimator animator = bubblingSurface();

        // Execute
        for (int tick = 0; tick < TICKS_PER_FRAME * 2; tick++) {
            animator.updateWhileHalted();
        }

        // Verify
        assertThat(animator.getCurrentFramePixels(lava())).as("The third picture").containsOnly(2);
    }

    private LavaLevelObject lava() {
        final LavaLevelObject lava = mock(LavaLevelObject.class);
        when(lava.getColorVariant()).thenReturn(ColorVariant.DEFAULT);
        return lava;
    }

    private LavaAnimator bubblingSurface() throws ReflectiveOperationException {
        final LavaAnimator animator;
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(PowerSwitchTimeWindow.class))
                .thenReturn(mock(PowerSwitchTimeWindow.class));
            animator = new LavaAnimator();
        }
        final AnimationImageResource frames = mock(AnimationImageResource.class);
        when(frames.number()).thenReturn(FRAMES);
        for (int frame = 0; frame < FRAMES; frame++) {
            final int[] pixels = new int[TILE_PIXELS];
            Arrays.fill(pixels, frame);
            when(frames.getFrameRgbData(frame)).thenReturn(pixels);
        }
        inject(animator, "animationFrames", frames);

        final Image image = mock(Image.class);
        when(image.getData(0)).thenReturn(ByteBuffer.allocate(TILE_PIXELS * 4));
        final Geometry layer = mock(Geometry.class, RETURNS_DEEP_STUBS);
        when(layer.getMaterial().getTextureParam("ColorMap").getTextureValue().getImage()).thenReturn(image);
        final GameEngine gameEngine = mock(GameEngine.class);
        when(gameEngine.getLayerGeometry(STATIC_ENVIRONMENT)).thenReturn(layer);

        animator.registerLevel(layer, new LevelSceneDimensions(1, 1));
        animator.add(new LavaLevelObject(gameEngine, of(0, 0), true));
        return animator;
    }

    private void inject(final LavaAnimator animator, final String name, final Object value)
        throws ReflectiveOperationException {
        final Field field = LavaAnimator.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(animator, value);
    }
}
