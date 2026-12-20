package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.converter.ImageResourceConverter;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

/** A fortress run is drawn with the fortress version of a sprite wherever one exists, and the default one otherwise. */
class SpriteSetTest {
    private static final String QUESTION_BLOCK = "classpath:/sprites/object/block/question/frame_0.png";
    private static final String FORTRESS_QUESTION_BLOCK =
        "classpath:/sprites/fortress/object/block/question/frame_0.png";
    private static final String GOOMBA = "sprites/enemy/goomba/normal/goomba_left.png";
    private static final String PLAYER = "sprites/player/mario/map/icon/tanooki.png";

    private final FortressSpritePath fortressSpritePath = new FortressSpritePath();

    @Test
    @DisplayName("A sprite's fortress version has the same path below sprites/fortress, with or without classpath:")
    void theFortressVersionMirrorsThePath() {
        // Execute & Verify
        assertThat(fortressSpritePath.findFor(QUESTION_BLOCK)).contains(FORTRESS_QUESTION_BLOCK);
        assertThat(fortressSpritePath.findFor(GOOMBA)).contains("sprites/fortress/enemy/goomba/normal/goomba_left.png");
        assertThat(fortressSpritePath.findFor(PLAYER)).as("The player looks the same in a fortress").isEmpty();
        assertThat(fortressSpritePath.findFor(FORTRESS_QUESTION_BLOCK)).isEmpty();
    }

    @Test
    @DisplayName("The default set resolves every sprite to itself, the fortress set to its fortress version if any")
    void theSetResolvesThePath() {
        // Prepare
        final SpriteSet spriteSet = new SpriteSet();

        // Execute
        final String byDefault = spriteSet.resolve(GOOMBA);
        final boolean changedToTheFortress = spriteSet.select(true);
        final boolean changedAgain = spriteSet.select(true);

        // Verify
        assertThat(byDefault).isEqualTo(GOOMBA);
        assertThat(changedToTheFortress).isTrue();
        assertThat(changedAgain).isFalse();
        assertThat(spriteSet.resolve(GOOMBA)).isEqualTo("sprites/fortress/enemy/goomba/normal/goomba_left.png");
        assertThat(spriteSet.resolve(PLAYER)).isEqualTo(PLAYER);
    }

    @Test
    @DisplayName("A picture with a fortress version hands out the fortress pixels while the fortress set is in use")
    void aPictureFollowsTheSet() {
        // Prepare
        final SpriteSet spriteSet = new SpriteSet();
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(ImageResource.class))
                .thenAnswer(invocation -> new ImageResource());
            beans.when(() -> StaticBeanFactory.getBean(SpriteSet.class)).thenReturn(spriteSet);
            final ImageResource picture = new ImageResourceConverter().convert(QUESTION_BLOCK);
            final ImageResource fortressPicture = new ImageResourceConverter().convert(FORTRESS_QUESTION_BLOCK);

            // Execute
            final int[] byDefault = picture.getRgbData().clone();
            spriteSet.select(true);
            final int[] inAFortress = picture.getRgbData().clone();

            // Verify
            assertThat(picture.getFortressVersion()).isNotNull();
            assertThat(picture.getDimensions()).isEqualTo(new DimensionsPixels(16, 16));
            assertThat(inAFortress).isEqualTo(fortressPicture.getRgbData()).isNotEqualTo(byDefault);
        }
    }
}
