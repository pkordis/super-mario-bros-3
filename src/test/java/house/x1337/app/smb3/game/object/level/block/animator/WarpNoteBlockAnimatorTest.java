package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.converter.AnimationImageResourceConverter;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.ImageResource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Value;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

class WarpNoteBlockAnimatorTest {
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private AnimationImageResource warpFrames;
    private AnimationImageResource plainFrames;

    @BeforeEach
    void prepare() throws NoSuchFieldException {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PowerSwitchTimeWindow.class))
            .thenReturn(new PowerSwitchTimeWindow());
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(ImageResource.class))
            .thenAnswer(invocation -> new ImageResource());
        warpFrames = frames(WarpNoteBlockAnimator.class);
        plainFrames = frames(NoteBlockAnimator.class);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("It paints the warp note block only")
    void itPaintsTheWarpNoteBlockOnly() {
        // Execute & Verify
        assertThat(new WarpNoteBlockAnimator().getSupportedTypes()).containsExactly(NOTE_BLOCK_WARP);
        assertThat(new NoteBlockAnimator().getSupportedTypes()).doesNotContain(NOTE_BLOCK_WARP);
    }

    @Test
    @DisplayName("Four tile-sized frames, the last a copy of the second, none of them the plain note block's")
    void itHasItsOwnFourFrames() {
        // Execute & Verify
        assertThat(warpFrames.number()).isEqualTo(4);
        assertThat(warpFrames.getDimensionsPixels().width()).isEqualTo(TILE_SPRITE_SIZE);
        assertThat(warpFrames.getFrameRgbData(3)).as("Fourth frame").isEqualTo(warpFrames.getFrameRgbData(1));
        for (int frame = 0; frame < 4; frame++) {
            assertThat(warpFrames.getFrameRgbData(frame)).as("Frame %d", frame)
                .isNotEqualTo(plainFrames.getFrameRgbData(frame));
        }
    }

    private AnimationImageResource frames(final Class<?> animatorType) throws NoSuchFieldException {
        final String framesPath = animatorType
            .getDeclaredField("animationFrames")
            .getAnnotation(Value.class)
            .value();
        return new AnimationImageResourceConverter().convert(framesPath);
    }
}
