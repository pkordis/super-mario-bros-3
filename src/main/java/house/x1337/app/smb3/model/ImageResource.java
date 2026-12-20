package house.x1337.app.smb3.model;

import  com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.sprite.SpriteSet;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.util.function.Supplier;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static lombok.AccessLevel.PRIVATE;

/**
 * A picture's pixels and its texture. A sprite with a fortress version ({@link #getFortressVersion()}) hands out the
 * fortress pixels and texture while the {@link SpriteSet} is the fortress one.
 */
@Getter
@Prototype
@Setter(PRIVATE)
@ToString(exclude = {"rgbData", "rgbDataLazyLoader", "fortressVersion", "spriteSet"})
@EqualsAndHashCode(exclude = {"rgbData", "rgbDataLazyLoader", "fortressVersion", "spriteSet"})
public class ImageResource implements GameRenderer {
    private Supplier<int[]> rgbDataLazyLoader = this::getRgbData;
    private int[] rgbData;
    private DimensionsPixels dimensions;
    @Setter
    private ImageResource fortressVersion;
    @Getter(PRIVATE)
    private SpriteSet spriteSet;

    @Getter(lazy = true)
    @Accessors(fluent = true)
    private final Texture defaultTexture = initTexture();

    public int[] getRgbData() {
        return isFortressInUse() ? fortressVersion.getRgbData() : defaultRgbData();
    }

    /** @return this picture's own pixels, whichever sprite set is in use */
    public int[] defaultRgbData() {
        if (rgbData == null) {
            rgbData = rgbDataLazyLoader.get();
        }
        return rgbData;
    }

    public Texture asTexture() {
        return isFortressInUse() ? fortressVersion.asTexture() : defaultTexture();
    }

    private boolean isFortressInUse() {
        if (fortressVersion == null) {
            return false;
        }
        if (spriteSet == null) {
            spriteSet = getBean(SpriteSet.class);
        }
        return spriteSet != null && spriteSet.isFortress();
    }

    private Texture initTexture() {
        assert dimensions != null;
        return loadTexture(defaultRgbData(), dimensions);
    }

    public static ImageResource fromData(
        final int[] rgbData,
        final int width,
        final int height
    ) {
        final ImageResource imageResource = getBean(ImageResource.class);
        imageResource.setRgbData(rgbData);
        imageResource.setDimensions(new DimensionsPixels(width, height));
        return imageResource;
    }

    public static ImageResource fromLazilyLoadedData(
        final Supplier<int[]> rgbDataLazyLoader,
        final int width,
        final int height
    ) {
        final ImageResource imageResource = getBean(ImageResource.class);
        imageResource.setRgbDataLazyLoader(rgbDataLazyLoader);
        imageResource.setDimensions(new DimensionsPixels(width, height));
        return imageResource;
    }

    public ImageResource copy() {
        final int[] clonedPixels = new int[dimensions.width() * dimensions.height()];
        System.arraycopy(rgbData, 0, clonedPixels, 0, clonedPixels.length);
        return fromData(clonedPixels, dimensions.width(), dimensions.height());
    }
}
