package house.x1337.app.smb3.model.game.enemy;

import house.x1337.app.smb3.model.ui.tile.Tile;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.PIPE_TERMINATION_PART;
import static java.lang.Math.floorDiv;

/**
 * Whether a pipe plant hangs from a ceiling pipe: the static environment holds a pipe termination tile right above
 * its stamp, whose rendering starter is the stamp's lower-left cell. The editor draws such a plant upside down and
 * the game grows it downwards, both asking from the rendering starter's top-left pixel.
 */
public interface CeilingPipeRules {
    default boolean isUnderACeilingPipe(
        final Tile[][] staticEnvironmentTiles,
        final int starterX,
        final int starterY
    ) {
        final int stampTop = starterY - TILE_SPRITE_SIZE;
        final int column = floorDiv(starterX, TILE_SPRITE_SIZE);
        final int row = floorDiv(stampTop - 1, TILE_SPRITE_SIZE);
        if (staticEnvironmentTiles == null || row < 0 || row >= staticEnvironmentTiles.length) {
            return false;
        }
        final Tile[] tiles = staticEnvironmentTiles[row];
        if (tiles == null || column < 0 || column >= tiles.length) {
            return false;
        }
        return tiles[column] != null && tiles[column].isOfType(PIPE_TERMINATION_PART);
    }
}
