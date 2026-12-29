package house.x1337.app.smb3.game.object.level.reward.core;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.sprite.ColorVariantSprites;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.util.GameRenderer;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

public interface RewardLevelObject extends ActiveLevelObject, GameEngineAware, GameRenderer {
    int POWER_UP_BOUNDING_BOX_HEIGHT = 8;
    int POWER_UP_BOUNDING_BOX_LEFT = 1;
    int POWER_UP_BOUNDING_BOX_TOP = 2;
    int POWER_UP_BOUNDING_BOX_WIDTH = 13;

    ImageResource getImageResource();
    Reward getRewardType();
    ColorVariant getColorVariant();
    void setColorVariant(ColorVariant colorVariant);
    boolean isCollected();
    boolean isExpired();
    void setExpired(boolean expired);

    @Override
    default AxisAlignedBoundingBox getBounds() {
        final PixelPosition position = getPosition();
        final double inclusiveLeft = position.x() + POWER_UP_BOUNDING_BOX_LEFT;
        final double inclusiveTop = position.y() + POWER_UP_BOUNDING_BOX_TOP;
        return new AxisAlignedBoundingBox(
            inclusiveLeft - 1,
            inclusiveTop - 1,
            inclusiveLeft + POWER_UP_BOUNDING_BOX_WIDTH + 1,
            inclusiveTop + POWER_UP_BOUNDING_BOX_HEIGHT + 1
        );
    }

    /** Draws the reward in {@code variant} from now on: the look of the block that dispensed it. */
    default void wear(final ColorVariant variant) {
        setColorVariant(variant);
        final Geometry sprite = getSpriteGeometry();
        if (sprite != null) {
            sprite.getMaterial().setTexture("ColorMap", getImageResource().asTexture());
        }
    }

    /** @param path a picture's path, naming the variant's folder with {@value ColorVariant#PLACEHOLDER} */
    default ImageResource inColorVariant(final String path) {
        return getBean(ColorVariantSprites.class).pictureOf(getType().getLabel(), path, getColorVariant());
    }

    default void motionUpdate() {
        // No motion by default
    }

    /** Whether a player's fireball passes through it without touching it. */
    default boolean isWeaponImmune() {
        return false;
    }

    default boolean isCollectable() {
        return true;
    }

    default boolean detachesOnCollect() {
        return false;
    }

    default boolean isExemptFromDeletionOffScreen() {
        return false;
    }

    @Override
    default void expire() {
        setExpired(true);
    }

    @Override
    default boolean isKilledByRammedObject() {
        return false;
    }
}
