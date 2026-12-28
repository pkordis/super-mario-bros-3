package house.x1337.app.smb3.model.game.player.level.asset;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.player.level.animator.FireAnimator;
import house.x1337.app.smb3.model.game.player.level.LevelScenePlayerAnimatorSpecifications;
import house.x1337.app.smb3.model.game.player.level.asset.loader.PlayerAnimatorAssetsLoader;
import house.x1337.app.smb3.model.game.player.level.dimension.NormalDimensions;

/** Super Mario's frames in the fire colours, and the throw poses in the order they are shown. */
public record FireAnimatorAssets(
    Texture still,
    Texture skid,
    Texture duck,
    Texture slide,
    Texture faceForward,
    Texture[] hold,
    Texture jump,
    Texture kick,
    Texture fastJump,
    Texture[] somersault,
    Texture[] walk,
    Texture[] run,
    Texture[] throwOnGround,
    Texture[] throwInAir,
    Texture[] swimStroke,
    Texture[] swimIdle
) implements LargeTaillessAnimatorAssets, NormalDimensions {
    private static final int[] WALK_OR_RUN_FRAME_SEQUENCE = {0, 1, 2, 1};

    public static void loadFor(final FireAnimator animator) {
        final FireAnimatorAssets assets = PlayerAnimatorAssetsLoader.load(FireAnimatorAssets.class, animator);
        animator.setAssets(assets);
        animator.setSpecifications(LevelScenePlayerAnimatorSpecifications
            .builder()
            .quadWidth(QUAD_WIDTH)
            .quadHeight(QUAD_HEIGHT)
            .rightPadding(RIGHT_PADDING)
            .kickLeadingOffset(KICK_LEADING_OFFSET)
            .walkFrameSequence(WALK_OR_RUN_FRAME_SEQUENCE)
            .runFrameSequence(WALK_OR_RUN_FRAME_SEQUENCE)
            .build()
        );
    }
}
