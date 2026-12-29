package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.resource.SuperMushroomImageResource;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mockStatic;

/** Every level object picture names its variant's folder, and variant 0's folder holds the file. */
class ColorVariantZeroSpritesTest {
    private final ColorVariantSprites sprites = new ColorVariantSprites();

    @Test
    @DisplayName("Each level object picture and Super Mushroom picture is in its type's 0/ folder")
    void everyPictureIsInTheZeroFolder() {
        // Prepare
        final Stream<String> pictures = Stream.concat(
            Arrays.stream(LevelObjectTypeSingleTiled.values())
                .map(LevelObjectTypeSingleTiled::getPicture)
                .filter(Objects::nonNull),
            Arrays.stream(SuperMushroomImageResource.values()).map(SuperMushroomImageResource::getPath)
        );

        try (MockedStatic<StaticBeanFactory> staticBeanFactory = mockStatic(StaticBeanFactory.class)) {
            staticBeanFactory.when(() -> StaticBeanFactory.getBean(ImageResource.class))
                .thenAnswer(invocation -> new ImageResource());

            // Execute & Verify
            pictures.forEach(picture -> {
                assertThat(picture).as(picture).contains(ColorVariant.PLACEHOLDER);
                assertThatCode(() -> sprites.pictureOf("type", picture, ColorVariant.DEFAULT))
                    .as(picture)
                    .doesNotThrowAnyException();
            });
        }
    }
}
