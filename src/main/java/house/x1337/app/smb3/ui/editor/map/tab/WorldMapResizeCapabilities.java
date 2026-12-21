package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.GridResizeEdge;
import house.x1337.app.smb3.ui.editor.component.GridSize;
import house.x1337.app.smb3.ui.editor.component.ResizableGrid;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;

/**
 * Set Size for a world map: the content a smaller size would cut, and the resize itself. Rows and columns go at the
 * start (top and left, so what stays moves down and right) or at the end (bottom and right) as the author chooses;
 * tiles, NPCs and Levels move with their cells. Without a choice the bottom-left corner stays in place.
 */
public interface WorldMapResizeCapabilities extends WorldMapLevelCapabilities, ResizableGrid {
    void setDimensions(WorldMapDimensions dimensions);
    void setImportGrid(Tile[][] importGrid);
    void refreshSize();

    @Override
    default GridSize getGridSize() {
        return new GridSize(getDimensions().columns(), getDimensions().rows());
    }

    @Override
    default Map<String, List<Coordinates>> findContentCutBy(
        final int newColumns,
        final int newRows
    ) {
        return findContentCutBy(newColumns, newRows, 0, newRows - getDimensions().rows());
    }

    @Override
    default Map<String, List<Coordinates>> findContentCutBy(
        final int newColumns,
        final int newRows,
        final GridResizeEdge edge
    ) {
        return findContentCutBy(
            newColumns,
            newRows,
            edge.shift(getDimensions().columns(), newColumns),
            edge.shift(getDimensions().rows(), newRows)
        );
    }

    @Override
    default void resizeGrid(
        final int newColumns,
        final int newRows
    ) {
        resizeGrid(newColumns, newRows, 0, newRows - getDimensions().rows());
    }

    @Override
    default void resizeGrid(
        final int newColumns,
        final int newRows,
        final GridResizeEdge edge
    ) {
        resizeGrid(
            newColumns,
            newRows,
            edge.shift(getDimensions().columns(), newColumns),
            edge.shift(getDimensions().rows(), newRows)
        );
    }

    private Map<String, List<Coordinates>> findContentCutBy(
        final int newColumns,
        final int newRows,
        final int columnShift,
        final int rowShift
    ) {
        final Map<String, List<Coordinates>> cut = new LinkedHashMap<>();
        for (final WorldMapLayer layer : getLayersBottomToTop()) {
            final Set<Coordinates> cells = cellsCutFrom(layer, newColumns, newRows, columnShift, rowShift);
            if (!cells.isEmpty()) {
                cut.put(layer.getType().getLabel(), List.copyOf(cells));
            }
        }
        final Set<Coordinates> levelCells = new TreeSet<>(TOP_TO_BOTTOM_LEFT_TO_RIGHT);
        for (final Level level : getLevels()) {
            if (isCutBy(level.getCell(), newColumns, newRows, columnShift, rowShift)) {
                levelCells.add(level.getCell());
            }
        }
        if (!levelCells.isEmpty()) {
            cut.put("Levels", List.copyOf(levelCells));
        }
        return cut;
    }

    /** Whatever ends up outside the new size is dropped; {@link #findContentCutBy} says what. */
    private void resizeGrid(
        final int newColumns,
        final int newRows,
        final int columnShift,
        final int rowShift
    ) {
        final WorldMapDimensions resized = new WorldMapDimensions(newColumns, newRows);
        for (final WorldMapLayer layer : getLayers().values()) {
            layer.setTiles(shiftedTiles(layer.getTiles(), newColumns, newRows, columnShift, rowShift));
            layer.setEnemyPlacements(shiftedPlacements(layer.getEnemyPlacements(), columnShift, rowShift, resized));
        }
        if (getImportGrid() != null) {
            setImportGrid(shiftedTiles(getImportGrid(), newColumns, newRows, columnShift, rowShift));
        }
        for (final Level level : getLevels()) {
            level.setCell(of(level.getCell().x() + columnShift, level.getCell().y() + rowShift));
            final Coordinates lock = level.getLockCell();
            if (lock != null) {
                final Coordinates moved = of(lock.x() + columnShift, lock.y() + rowShift);
                level.setLockCell(isInside(moved, resized) ? moved : null);
            }
        }
        getLevels().removeIf(level -> !isInside(level.getCell(), resized));
        setSelectedEnemyPlacement(null);
        setDimensions(resized);
        refreshSize();
    }

    private Set<Coordinates> cellsCutFrom(
        final WorldMapLayer layer,
        final int newColumns,
        final int newRows,
        final int columnShift,
        final int rowShift
    ) {
        final Set<Coordinates> cells = new TreeSet<>(TOP_TO_BOTTOM_LEFT_TO_RIGHT);
        final Tile[][] tiles = layer.getTiles();
        for (int row = 0; row < getDimensions().rows(); row++) {
            for (int column = 0; column < getDimensions().columns(); column++) {
                final Tile tile = tiles[row][column];
                if (tile != null && tile != NULL_TILE
                    && isCutBy(of(column, row), newColumns, newRows, columnShift, rowShift)) {
                    cells.add(of(column, row));
                }
            }
        }
        for (final EnemyPlacement placement : layer.getEnemyPlacements()) {
            if (isCutBy(placement.rendererCell(), newColumns, newRows, columnShift, rowShift)) {
                cells.add(placement.rendererCell());
            }
        }
        return cells;
    }

    private List<EnemyPlacement> shiftedPlacements(
        final List<EnemyPlacement> placements,
        final int columnShift,
        final int rowShift,
        final WorldMapDimensions resized
    ) {
        return new ArrayList<>(placements.stream()
            .map(placement -> placement.movedBy(columnShift * TILE_SPRITE_SIZE, rowShift * TILE_SPRITE_SIZE))
            .filter(placement -> isInside(placement.rendererCell(), resized))
            .toList());
    }
}
