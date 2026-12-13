package house.x1337.app.smb3.game.object.level.block.animation;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.block.animation.base.BaseNoteBlockBounceAnimation;
import house.x1337.app.smb3.model.game.Coordinates;

@Prototype
public final class NoteBlockBounceAnimation extends BaseNoteBlockBounceAnimation {
    private static final String SPRITE_ASSET_PATH = "sprites/object/block/note/normal/frame_1.png";

    public NoteBlockBounceAnimation(
        final GameEngine gameEngine,
        final Coordinates offset
    ) {
        super(
            gameEngine,
            offset
        );
    }

    @Override
    protected String getSpriteAssetPath() {
        return SPRITE_ASSET_PATH;
    }
}
