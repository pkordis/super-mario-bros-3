package house.x1337.app.smb3.model.service;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.List;

/**
 * Pixels of an imported image that more than one stored tile has, each of another type: the author picks the one the
 * import puts in its cells.
 *
 * @param candidates the tiles to choose from, never fewer than two
 * @param cells      the cells holding these pixels, as column ({@code x}) and row ({@code y})
 */
public record TileAmbiguity(
    String sha256,
    List<Tile> candidates,
    List<Coordinates> cells
) {}
