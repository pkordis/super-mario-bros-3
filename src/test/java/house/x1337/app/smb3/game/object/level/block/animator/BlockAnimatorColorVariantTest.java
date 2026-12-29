package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.converter.AnimationImageResourceConverter;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.game.sprite.ColorVariantSprites;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** One animator per block type paints each block with the frames of its own color variant, loaded on first use. */
class BlockAnimatorColorVariantTest {
    private static final String VARIANT_0_FRAMES = "classpath:/sprites/object/block/question/0/frame_{0,3}.png";
    private static final String VARIANT_1_FRAMES = "classpath:/sprites/object/block/question/1/frame_{0,3}.png";

    private final ColorVariantSprites sprites = new ColorVariantSprites();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private QuestionBlockAnimator animator;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(ImageResource.class))
            .thenAnswer(invocation -> new ImageResource());
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(ColorVariantSprites.class)).thenReturn(sprites);
        animator = new QuestionBlockAnimator();
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A block of variant 0 is painted with the 0/ frames, a block of variant 1 with the 1/ ones")
    void eachBlockIsPaintedInItsVariant() {
        // Prepare
        final AnimationImageResource variant0 = new AnimationImageResourceConverter().convert(VARIANT_0_FRAMES);
        final AnimationImageResource variant1 = new AnimationImageResourceConverter().convert(VARIANT_1_FRAMES);

        // Execute
        final int[] plain = animator.getCurrentFramePixels(block(ColorVariant.DEFAULT));
        final int[] dark = animator.getCurrentFramePixels(block(new ColorVariant(1)));

        // Verify
        assertThat(plain).isEqualTo(variant0.getFrameRgbData(0));
        assertThat(dark).isEqualTo(variant1.getFrameRgbData(0)).isNotEqualTo(plain);
    }

    @Test
    @DisplayName("A variant's frames are loaded once")
    void framesAreLoadedOnce() {
        // Execute & Verify
        final ColorVariant one = new ColorVariant(1);
        assertThat(animator.framesOf(block(one))).isSameAs(animator.framesOf(block(one)));
        final ColorVariant zero = ColorVariant.DEFAULT;
        assertThat(animator.framesOf(block(zero))).isSameAs(animator.framesOf(block(zero)));
    }

    @Test
    @DisplayName("A block in a variant that has no frames fails, naming its type, the variant and the missing file")
    void aMissingVariantFails() {
        // Prepare
        final Block block = block(new ColorVariant(12));
        when(block.getType()).thenReturn(QUESTION_BLOCK);

        // Execute & Verify
        assertThatThrownBy(() -> animator.getCurrentFramePixels(block))
            .isInstanceOfSatisfying(MissingColorVariantSpritesException.class, missing -> {
                assertThat(missing.getObjectType()).isEqualTo(QUESTION_BLOCK.getLabel());
                assertThat(missing.getVariant()).isEqualTo(new ColorVariant(12));
            })
            .hasMessageContaining("sprites/object/block/question/12/frame_0.png");
    }

    private Block block(final ColorVariant variant) {
        final Block block = mock(Block.class);
        when(block.getColorVariant()).thenReturn(variant);
        return block;
    }
}
