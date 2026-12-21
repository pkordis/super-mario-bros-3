package house.x1337.app.smb3.util.factory;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;

/**
 * Spreads the tile grid of a PNG import over the world map layers. A typed tile goes to the layer its type owns on a
 * world map; an untyped one, or one whose type owns no world map layer, is left out until it is typed and the grid is
 * routed again. The Background layer fills its empty cells with its most frequent tile when that tile covers at least
 * {@value #BACKGROUND_DOMINANCE_PERCENT}% of the map; every other empty cell gets {@code NULL_TILE}. A tile an NPC was
 * made from is not routed as a tile: the NPC is placed on its cell, on Active Map Objects. See
 * {@code kb/world-map-editor.md}, "Import from PNG".
 */
@Singleton
public final class WorldMapImportRouter {
    static final int BACKGROUND_DOMINANCE_PERCENT = 60;

    public Map<WorldMapLayerType, WorldMapLayer> route(
        final Tile[][] grid,
        final WorldMapDimensions dimensions
    ) {
        final int rows = dimensions.rows();
        final int columns = dimensions.columns();
        final Map<WorldMapLayerType, Tile[][]> matrices = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            matrices.put(type, new Tile[rows][columns]);
        }
        final List<EnemyPlacement> npcs = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                final Tile cell = cellOf(grid, row, column);
                if (cell != null && cell.getReplacedByEnemyStampId() != null) {
                    npcs.add(new EnemyPlacement(
                        cell.getReplacedByEnemyStampId(), column * TILE_SPRITE_SIZE, row * TILE_SPRITE_SIZE));
                    continue;
                }
                final WorldMapLayerType owningLayer = owningLayerOf(cell);
                if (owningLayer != null) {
                    matrices.get(owningLayer)[row][column] = grid[row][column];
                }
            }
        }

        final Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final Tile[][] tiles = matrices.get(type);
            fillEmptyCells(tiles, type == BACKGROUND ? dominantTileOf(tiles) : NULL_TILE);
            layers.put(type, WorldMapLayer.builder()
                .type(type)
                .visible(true)
                .tiles(tiles)
                .enemyPlacements(type == ACTIVE_MAP_OBJECTS ? npcs : new ArrayList<>())
                .build());
        }
        return layers;
    }

    private Tile cellOf(
        final Tile[][] grid,
        final int row,
        final int column
    ) {
        return grid != null && grid[row] != null ? grid[row][column] : null;
    }

    private WorldMapLayerType owningLayerOf(final Tile tile) {
        final TileType type = tile == null ? null : tile.getType();
        return type == null ? null : type.getWorldMapLayerOwningType();
    }

    private Tile dominantTileOf(final Tile[][] tiles) {
        final Map<Integer, Integer> countsByTileId = new HashMap<>();
        final Map<Integer, Tile> tilesById = new HashMap<>();
        int cells = 0;
        for (final Tile[] row : tiles) {
            for (final Tile tile : row) {
                cells++;
                if (tile != null) {
                    countsByTileId.merge(tile.getId(), 1, Integer::sum);
                    tilesById.putIfAbsent(tile.getId(), tile);
                }
            }
        }
        Tile dominant = NULL_TILE;
        int dominantCount = 0;
        for (final Map.Entry<Integer, Integer> entry : countsByTileId.entrySet()) {
            if (entry.getValue() > dominantCount) {
                dominantCount = entry.getValue();
                dominant = tilesById.get(entry.getKey());
            }
        }
        return dominantCount * 100 >= BACKGROUND_DOMINANCE_PERCENT * cells ? dominant : NULL_TILE;
    }

    private void fillEmptyCells(
        final Tile[][] tiles,
        final Tile fill
    ) {
        for (final Tile[] row : tiles) {
            for (int column = 0; column < row.length; column++) {
                if (row[column] == null) {
                    row[column] = fill;
                }
            }
        }
    }
}
