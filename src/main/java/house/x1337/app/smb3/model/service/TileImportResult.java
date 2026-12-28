package house.x1337.app.smb3.model.service;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.List;

/**
 * An image cut into tiles. The cells of an {@link TileAmbiguity ambiguity} hold its first candidate until
 * {@link #resolve} puts the chosen one there.
 */
public record TileImportResult(
    Tile[][] grid,
    int rows,
    int columns,
    List<Tile> newTiles,
    List<TileAmbiguity> ambiguities
) {
    public TileImportResult(
        final Tile[][] grid,
        final int rows,
        final int columns,
        final List<Tile> newTiles
    ) {
        this(grid, rows, columns, newTiles, List.of());
    }

    public void resolve(
        final TileAmbiguity ambiguity,
        final Tile choice
    ) {
        for (final Coordinates cell : ambiguity.cells()) {
            grid[cell.y()][cell.x()] = choice;
        }
    }
}
