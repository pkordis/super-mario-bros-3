package house.x1337.app.smb3.game.object.level.block.animation.base;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.DOWN;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.UP;

/**
 * Bounces a note block: up when it is struck from below or from the side, down and back up when the player lands on
 * it. The note block's own animation is paused for the duration, and the moving block wears a single, still frame of
 * the block's look.
 */
@Getter
public abstract class BaseNoteBlockBounceAnimation extends BlockBounceAnimation {
    private final ColorVariant colorVariant;
    private LevelSceneObjectAnimatorSingleTiled<?> animator;
    private boolean sinking;

    protected BaseNoteBlockBounceAnimation(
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

    protected abstract String getSpriteAssetPath();

    public void configure(
        final LevelSceneObjectAnimatorSingleTiled<?> animator,
        final boolean sinking
    ) {
        this.animator = animator;
        this.sinking = sinking;
        // The bounce started in the constructor, before the animator was known, so the animation is paused here
        animator.pauseAt(getOffset());
    }

    /**
     * The vertical velocity, in pixels per frame with positive downwards, that keeps something on top of a sinking
     * block moving with it on the block's next tick.
     */
    public double getRiderYVelocity() {
        return getCurrentVelocity() / (double) TILE_SPRITE_SIZE;
    }

    @Override
    protected BlockBounceDirection getDirection() {
        return sinking ? DOWN : UP;
    }

    @Override
    protected Texture generateSpriteTexture(final GameEngine gameEngine) {
        return loadTexture(gameEngine.getAssetManager(), colorVariant.pathOf(getSpriteAssetPath()));
    }

    @Override
    public void onAnimationStop(final Coordinates offset) {
        animator.resumeAt(offset);
    }
}
