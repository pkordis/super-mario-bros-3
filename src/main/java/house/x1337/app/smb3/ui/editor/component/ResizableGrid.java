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
 * A grid of tiles that {@link GridResizer} resizes. By default the bottom-left corner stays in place: rows are added
 * or removed at the top, columns at the right. A grid that lets the author choose a {@link GridResizeEdge} overrides
 * the edge-taking methods.
 */
public interface ResizableGrid {
    GridSize getGridSize();

    /**
     * @return the cells holding content that a resize to this size would cut, in the current coordinates, grouped
     *     under a heading per layer or marker; empty when nothing would be lost
     */
    Map<String, List<Coordinates>> findContentCutBy(int newColumns, int newRows);

    void resizeGrid(int newColumns, int newRows);

    default Map<String, List<Coordinates>> findContentCutBy(
        final int newColumns,
        final int newRows,
        final GridResizeEdge edge
    ) {
        return findContentCutBy(newColumns, newRows);
    }

    default void resizeGrid(
        final int newColumns,
        final int newRows,
        final GridResizeEdge edge
    ) {
        resizeGrid(newColumns, newRows);
    }

    default boolean isCutBy(
        final Coordinates cell,
        final int newColumns,
        final int newRows
    ) {
        return isCutBy(cell, newColumns, newRows, 0, newRows - getGridSize().rows());
    }

    default boolean isCutBy(
        final Coordinates cell,
        final int newColumns,
        final int newRows,
        final int columnShift,
        final int rowShift
    ) {
        final int column = cell.x() + columnShift;
        final int row = cell.y() + rowShift;
        return column < 0 || row < 0 || column >= newColumns || row >= newRows;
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
        return shiftedTiles(tiles, newColumns, newRows, 0, rowShift);
    }

    default Tile[][] shiftedTiles(
        final Tile[][] tiles,
        final int newColumns,
        final int newRows,
        final int columnShift,
        final int rowShift
    ) {
        final GridSize size = getGridSize();
        final Tile[][] shifted = emptyTiles(newRows, newColumns);
        final int firstColumn = max(0, columnShift);
        final int columnsCopied = min(size.columns() + columnShift, newColumns) - firstColumn;
        if (columnsCopied <= 0) {
            return shifted;
        }
        for (int row = max(0, rowShift); row < newRows; row++) {
            final int sourceRow = row - rowShift;
            if (sourceRow >= size.rows()) {
                break;
            }
            System.arraycopy(tiles[sourceRow], firstColumn - columnShift, shifted[row], firstColumn, columnsCopied);
        }
        return shifted;
    }
}
