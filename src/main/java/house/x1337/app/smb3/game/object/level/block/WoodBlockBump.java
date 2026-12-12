package house.x1337.app.smb3.game.object.level.block;

import house.x1337.app.smb3.game.object.level.block.animation.WoodBlockBounceAnimation;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;

import java.util.Optional;

/**
 * A wood block's bump, with the player who ran into its side. A bump up, from a tail or a kicked shell, has none.
 */
public record WoodBlockBump(
    WoodBlockBounceAnimation animation,
    Optional<LevelScenePlayer> bumper
) {
    public boolean isAt(final Coordinates offset) {
        return animation.getOffset().equals(offset);
    }
}
