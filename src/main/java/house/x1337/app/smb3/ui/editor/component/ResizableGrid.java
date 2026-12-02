package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static java.lang.Math.max;
import static java.lang.Math.min;

/**
 * A grid of tiles that {@link GridResizer} resizes keeping its bottom-left corner in place: rows are added or removed
 * at the top, columns at the right.
 */
public interface ResizableGrid {
    GridSize getGridSize();

    /**
     * @return the cells holding content that a resize to this size would cut, in the current coordinates, grouped
     *     under a heading per layer or marker; empty when nothing would be lost
     */
    Map<String, List<Coordinates>> findContentCutBy(int newColumns, int newRows);

    void resizeGrid(int newColumns, int newRows);

    default boolean isCutBy(
        final Coordinates cell,
        final int newColumns,
        final int newRows
    ) {
        return cell.y() < getGridSize().rows() - newRows || cell.x() >= newColumns;
    }

    default Tile[][] emptyTiles(
        final int rows,
        final int cols
    ) {
        final Tile[][] tiles = new Tile[rows][cols];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }

    default Tile[][] shiftedTiles(
        final Tile[][] tiles,
        final int newColumns,
        final int newRows,
        final int rowShift
    ) {
        final GridSize size = getGridSize();
        final Tile[][] shifted = emptyTiles(newRows, newColumns);
        for (int row = max(0, rowShift); row < newRows; row++) {
            final int sourceRow = row - rowShift;
            if (sourceRow >= size.rows()) {
                break;
            }
            System.arraycopy(tiles[sourceRow], 0, shifted[row], 0, min(size.columns(), newColumns));
        }
        return shifted;
    }
}
