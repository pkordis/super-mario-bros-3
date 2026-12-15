package house.x1337.app.smb3.util.extractor;

import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.provider.TilesProvider;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;

public interface TilesExtractor {
    TilesProvider getTilesProvider();

    default int[] extractTileIds(final Tile[][] tiles) {
        if (tiles == null) {
            return null;
        }
        final int rows = tiles.length;
        final int columns = (rows > 0 && tiles[0] != null) ? tiles[0].length : 0;
        final int[] ids = new int[rows * columns];
        for (int r = 0; r < rows; r++) {
            final Tile[] row = tiles[r];
            for (int c = 0; c < columns; c++) {
                final int id = (row != null && c < row.length && row[c] != null)
                        ? row[c].getId()
                        : NULL_TILE.getId();
                ids[r * columns + c] = id;
            }
        }
        return ids;
    }

    /**
     * Resolves a flat, row-major run of tile ids, {@code tileIds[row * columns + column]}, into a {@code rows x
     * columns} grid of tiles. Missing or unknown ids become {@code NULL_TILE}, so the grid never has gaps.
     */
    default Tile[][] toTileGrid(final int[] tileIds, final int rows, final int columns) {
        final Tile[][] tiles = new Tile[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                final int index = row * columns + column;
                final int id = (tileIds != null && index < tileIds.length)
                    ? tileIds[index]
                    : NULL_TILE.getId();
                tiles[row][column] = getTilesProvider().findById(id).orElse(NULL_TILE);
            }
        }
        return tiles;
    }
}
