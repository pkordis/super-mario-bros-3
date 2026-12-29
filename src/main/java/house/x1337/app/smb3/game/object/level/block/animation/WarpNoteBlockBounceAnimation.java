package house.x1337.app.smb3.game.object.level.block.animation;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.block.animation.base.BaseNoteBlockBounceAnimation;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;

@Prototype
public final class WarpNoteBlockBounceAnimation extends BaseNoteBlockBounceAnimation {
    private static final String SPRITE_ASSET_PATH = "sprites/object/block/note/warp/{variant}/frame_1.png";

    public WarpNoteBlockBounceAnimation(
        final GameEngine gameEngine,
        final Coordinates offset,
        final ColorVariant colorVariant
    ) {
        super(
            gameEngine,
            offset,
            colorVariant
        );
    }

    @Override
    protected String getSpriteAssetPath() {
        return SPRITE_ASSET_PATH;
    }
}
