package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.converter.AnimationImageResourceConverter;
import house.x1337.app.smb3.converter.ImageResourceConverter;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads the pictures and animation frames of a color variant from its sprite folder, once each. A variant whose file
 * is missing fails at once with a {@link MissingColorVariantSpritesException} naming the object type, the variant and
 * the file: there is no fallback to another variant.
 */
@Singleton
public class ColorVariantSprites {
    private final ImageResourceConverter imageResourceConverter = new ImageResourceConverter();
    private final AnimationImageResourceConverter animationConverter = new AnimationImageResourceConverter();
    private final Map<String, ImageResource> pictures = new ConcurrentHashMap<>();
    private final Map<String, AnimationImageResource> frames = new ConcurrentHashMap<>();

    /**
     * @param objectType names the object in the error
     * @param path       the file, naming the variant's folder with {@value ColorVariant#PLACEHOLDER}; it may carry the
     *                   {@code classpath:} prefix
     * @throws MissingColorVariantSpritesException when the variant has no such file
     */
    public ImageResource pictureOf(
        final String objectType,
        final String path,
        final ColorVariant variant
    ) {
        try {
            return pictures.computeIfAbsent(variant.pathOf(path), imageResourceConverter::convertExisting);
        } catch (final IllegalStateException missing) {
            throw new MissingColorVariantSpritesException(objectType, variant, missing);
        }
    }

    /**
     * @param objectType names the object in the error
     * @param pattern    the frames, as an {@code AnimationImageResource} pattern naming the variant's folder with
     *                   {@value ColorVariant#PLACEHOLDER}
     * @throws MissingColorVariantSpritesException when the variant lacks one of the frames
     */
    public AnimationImageResource framesOf(
        final String objectType,
        final String pattern,
        final ColorVariant variant
    ) {
        try {
            return frames.computeIfAbsent(variant.pathOf(pattern), animationConverter::convertExisting);
        } catch (final IllegalStateException missing) {
            throw new MissingColorVariantSpritesException(objectType, variant, missing);
        }
    }
}
