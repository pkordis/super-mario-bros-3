package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.sprite.LevelObjectPictures;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.invocation.InvocationOnMock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.COIN_FLIPPING;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SOLID_OBJECT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A single-tiled level object with a picture looks like that picture whatever tile is painted in its cell; one
 * without a picture looks like its tile.
 */
class LevelObjectRecordTileImageTest {
    private final List<ImageResource> images = new ArrayList<>();
    private final LevelObjectPictures pictures = mock(LevelObjectPictures.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private ImageResource coinPicture;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class, this::answer);
        coinPicture = ImageResource.fromData(new int[] {9}, 1, 1);
        when(pictures.pictureOf(COIN_FLIPPING)).thenReturn(Optional.of(coinPicture));
        when(pictures.pictureOf(SOLID_OBJECT)).thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Every tile linked to a level object with a picture is drawn with the picture")
    void aPictureWinsOverTheTile() {
        // Prepare
        final LevelObjectRecord coin = LevelObjectRecord.builder().id(1500).type(COIN_FLIPPING.name()).build();

        // Execute
        coin.toLevelObject(mock(GameEngine.class), of(0, 0), Tile.builder().id(2000).argbData(new int[] {1}).build());
        coin.toLevelObject(mock(GameEngine.class), of(1, 0), Tile.builder().id(2001).argbData(new int[] {2}).build());

        // Verify
        assertThat(images).containsExactly(coinPicture, coinPicture);
    }

    @Test
    @DisplayName("A level object without a picture is drawn with the pixels of its tile")
    void noPictureKeepsTheTile() {
        // Prepare
        final LevelObjectRecord solid = LevelObjectRecord.builder().id(1501).type(SOLID_OBJECT.name()).build();
        final int[] grey = {3, 3, 3};

        // Execute
        solid.toLevelObject(mock(GameEngine.class), of(0, 0), Tile.builder().id(2002).argbData(grey).build());

        // Verify
        assertThat(images).extracting(ImageResource::getRgbData).containsExactly(grey);
    }

    private Object answer(final InvocationOnMock invocation) {
        final List<Object> arguments = new ArrayList<>();
        for (final Object argument : invocation.getArguments()) {
            if (argument instanceof final Object[] array) {
                arguments.addAll(Arrays.asList(array));
            } else {
                arguments.add(argument);
            }
        }
        if (arguments.getFirst() == ImageResource.class) {
            return new ImageResource();
        }
        if (arguments.getFirst() == LevelObjectPictures.class) {
            return pictures;
        }
        for (final Object argument : arguments) {
            if (argument instanceof final ImageResource image) {
                images.add(image);
            }
        }
        return mock(LevelObject.class);
    }
}
