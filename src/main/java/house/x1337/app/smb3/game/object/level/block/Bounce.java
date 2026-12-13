package house.x1337.app.smb3.game.object.level.block;

import house.x1337.app.smb3.game.object.level.block.animation.base.BaseNoteBlockBounceAnimation;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;

import java.util.Optional;

/**
 * One note block bounce. {@code warp} is set for a warp note block, whose boosted launch sends the rider through its
 * warp portal.
 */
public record Bounce(
    BaseNoteBlockBounceAnimation animation,
    Optional<LevelScenePlayer> rider,
    boolean warp
) {
    public boolean isAt(final Coordinates offset) {
        return animation.getOffset().equals(offset);
    }
}
