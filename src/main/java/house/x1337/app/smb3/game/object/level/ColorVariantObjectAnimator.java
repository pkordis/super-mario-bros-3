package house.x1337.app.smb3.game.object.level;

import house.x1337.app.smb3.game.sprite.ColorVariantSprites;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/**
 * Animates single-tiled level objects that come in color variants: each object is painted with the frames of its own
 * variant, loaded from {@link #getAnimationFramesPath()} on first use.
 */
public abstract class ColorVariantObjectAnimator<A extends AnimatableLevelObject>
        extends LevelSceneObjectAnimatorSingleTiled<A> {
    private final Map<ColorVariant, AnimationImageResource> framesByVariant = new ConcurrentHashMap<>();

    /** @return the frames' pattern, naming the variant's folder with {@value ColorVariant#PLACEHOLDER} */
    protected abstract String getAnimationFramesPath();

    /** @throws MissingColorVariantSpritesException when the object's variant lacks one of the frames */
    @Override
    public AnimationImageResource framesOf(final A object) {
        return framesByVariant.computeIfAbsent(
            object.getColorVariant(),
            variant -> getBean(ColorVariantSprites.class)
                .framesOf(objectTypeOf(object), getAnimationFramesPath(), variant)
        );
    }

    /**
     * @param path a picture's path, naming the variant's folder with {@value ColorVariant#PLACEHOLDER}
     * @throws MissingColorVariantSpritesException when the object's variant has no such picture
     */
    protected ImageResource pictureOf(
        final String path,
        final A object
    ) {
        return getBean(ColorVariantSprites.class).pictureOf(objectTypeOf(object), path, object.getColorVariant());
    }

    private String objectTypeOf(final A object) {
        return object.getType() == null ? object.getClass().getSimpleName() : object.getType().getLabel();
    }
}
