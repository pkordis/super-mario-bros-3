package house.x1337.app.smb3.game.object.level.block.animation;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.object.level.block.animation.base.BlockBounceAnimation;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

/**
 * Bumps a wood block sideways, away from the player who ran into it, or up when a tail or a kicked shell strikes it.
 * The moving block is a plain beveled block, without the wood grain of the tile.
 */
@Getter
@Prototype
public final class WoodBlockBounceAnimation extends BlockBounceAnimation {
    private static final String SPRITE_ASSET_PATH = "sprites/object/block/wood/{variant}/bump.png";

    private final ColorVariant colorVariant;
    private LevelSceneObjectAnimatorSingleTiled<?> animator;
    private BlockBounceDirection direction;

    public WoodBlockBounceAnimation(
        final GameEngine gameEngine,
        final Coordinates offset,
        final ColorVariant colorVariant
    ) {
        this.colorVariant = colorVariant;
        super(
            gameEngine,
            offset
        );
    }

    public void configure(
        final LevelSceneObjectAnimatorSingleTiled<?> animator,
        final BlockBounceDirection direction
    ) {
        this.animator = animator;
        this.direction = direction;
        // The bump started in the constructor, before the animator was known, so the animation is paused here
        animator.pauseAt(getOffset());
    }

    @Override
    protected Texture generateSpriteTexture(final GameEngine gameEngine) {
        return loadTexture(gameEngine.getAssetManager(), colorVariant.pathOf(SPRITE_ASSET_PATH));
    }

    @Override
    public void onAnimationStop(final Coordinates offset) {
        animator.resumeAt(offset);
    }
}
