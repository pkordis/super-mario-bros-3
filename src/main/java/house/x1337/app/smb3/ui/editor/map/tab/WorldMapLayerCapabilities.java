package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_START;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.util.Comparator.comparingInt;

/** The layers of a world map being edited, and the queries and moves that run over the tiles of all of them. */
public interface WorldMapLayerCapabilities {
    Comparator<Coordinates> TOP_TO_BOTTOM_LEFT_TO_RIGHT = comparingInt(Coordinates::y)
        .thenComparingInt(Coordinates::x);

    Map<WorldMapLayerType, WorldMapLayer> getLayers();
    WorldMapLayerType getActiveLayerType();
    WorldMapDimensions getDimensions();
    Tile[][] getImportGrid();
    WorldMapEditorGrid getGrid();

    default List<WorldMapLayer> getLayersBottomToTop() {
        return getLayers().values().stream().sorted(comparingInt(layer -> layer.getType().getOrder())).toList();
    }

    default WorldMapLayer getLayer(final WorldMapLayerType type) {
        return getLayers().get(type);
    }

    default WorldMapLayer getActiveLayer() {
        return getLayers().get(getActiveLayerType());
    }

    default boolean isOutsideTheMap(final Coordinates cell) {
        return cell == null || !isInside(cell, getDimensions());
    }

    default boolean isInside(final Coordinates cell, final WorldMapDimensions size) {
        return cell.x() >= 0 && cell.y() >= 0 && cell.x() < size.columns() && cell.y() < size.rows();
    }

    default boolean importsTile(final int tileId) {
        if (getImportGrid() == null) {
            return false;
        }
        for (final Tile[] row : getImportGrid()) {
            for (final Tile cell : row) {
                if (cell != null && cell.getId() == tileId) {
                    return true;
                }
            }
        }
        return false;
    }

    default int countTileCellsOutside(
        final int tileId,
        final WorldMapLayerType target
    ) {
        int cells = 0;
        for (final WorldMapLayer layer : getLayers().values()) {
            if (layer.getType() == target) {
                continue;
            }
            for (final Tile[] row : layer.getTiles()) {
                for (final Tile cell : row) {
                    if (cell != null && cell.getId() == tileId) {
                        cells++;
                    }
                }
            }
        }
        return cells;
    }

    default List<Coordinates> findStartTileCells() {
        final Set<Coordinates> cells = new TreeSet<>(TOP_TO_BOTTOM_LEFT_TO_RIGHT);
        for (final WorldMapLayer layer : getLayers().values()) {
            final Tile[][] tiles = layer.getTiles();
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    final Tile tile = tiles[row][column];
                    if (tile != null && tile.getType() == MAP_START) {
                        cells.add(of(column, row));
                    }
                }
            }
        }
        return List.copyOf(cells);
    }

    /**
     * Moves each cell holding the tile in a layer other than {@code target} into the same cell of {@code target},
     * overwriting what that cell held, and clears it where it was.
     */
    default void moveTile(
        final Tile tile,
        final WorldMapLayerType target
    ) {
        final Tile[][] targetTiles = getLayers().get(target).getTiles();
        for (final WorldMapLayer layer : getLayers().values()) {
            if (layer.getType() == target) {
                continue;
            }
            final Tile[][] tiles = layer.getTiles();
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    if (tiles[row][column] != null && tiles[row][column].getId() == tile.getId()) {
                        tiles[row][column] = NULL_TILE;
                        targetTiles[row][column] = tile;
                    }
                }
            }
        }
        getGrid().repaint();
    }

    /**
     * Puts the NPC made from {@code tile} in place of the tile: every cell of every layer holding it is emptied and the
     * NPC placed on Active Map Objects at it, unless it is there already.
     */
    default void replaceTileWithItsNpc(final Tile tile) {
        final List<EnemyPlacement> npcs = getLayers().get(ACTIVE_MAP_OBJECTS).getEnemyPlacements();
        for (final WorldMapLayer layer : getLayers().values()) {
            final Tile[][] tiles = layer.getTiles();
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    if (tiles[row][column] == null || tiles[row][column].getId() != tile.getId()) {
                        continue;
                    }
                    tiles[row][column] = NULL_TILE;
                    final EnemyPlacement npc = new EnemyPlacement(
                        tile.getReplacedByEnemyStampId(), column * TILE_SPRITE_SIZE, row * TILE_SPRITE_SIZE);
                    if (!npcs.contains(npc)) {
                        npcs.add(npc);
                    }
                }
            }
        }
        getGrid().repaint();
    }

    /** Puts {@code to} in every cell of every layer, and of the import grid, holding {@code from}. */
    default void replaceTile(
        final Tile from,
        final Tile to
    ) {
        for (final WorldMapLayer layer : getLayers().values()) {
            replaceTileIn(layer.getTiles(), from, to);
        }
        if (getImportGrid() != null) {
            replaceTileIn(getImportGrid(), from, to);
        }
        getGrid().invalidateTile(to.getId());
        getGrid().repaint();
    }

    private void replaceTileIn(
        final Tile[][] tiles,
        final Tile from,
        final Tile to
    ) {
        for (final Tile[] row : tiles) {
            for (int column = 0; column < row.length; column++) {
                if (row[column] != null && row[column].getId() == from.getId()) {
                    row[column] = to;
                }
            }
        }
    }
}
