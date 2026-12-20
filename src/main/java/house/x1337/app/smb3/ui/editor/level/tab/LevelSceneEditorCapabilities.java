package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.GridSize;
import house.x1337.app.smb3.ui.editor.component.ResizableGrid;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.TOAD_SPAWN_POINT;
import static house.x1337.app.smb3.model.game.Coordinates.of;

public interface LevelSceneEditorCapabilities extends LevelSceneLayerCapabilities, ResizableGrid {
    Coordinates getRenderingStarter();
    Coordinates getSpawnPoint();
    Coordinates getToadSpawnPoint();
    Coordinates getViewportTop();
    void eraseAt(Coordinates cell, Coordinates of);
    void paintTile(Coordinates cell, Coordinates enemyPixel);

    @Override
    default GridSize getGridSize() {
        final LevelSceneDimensions levelSceneDimensions = getLevelSceneDimensions();
        return new GridSize(levelSceneDimensions.columns(), levelSceneDimensions.rows());
    }

    /** Whether the tab was built from a PNG import whose grid holds the tile. */
    default boolean importsTile(final int tileId) {
        final Tile[][] importGrid = getImportGrid();
        if (importGrid == null) {
            return false;
        }
        for (final Tile[] row : importGrid) {
            for (final Tile cell : row) {
                if (cell != null && cell.getId() == tileId) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Moves each cell holding the tile in a layer other than {@code target} into the same cell of {@code target},
     * overwriting what that cell held, and clears it where it was.
     */
    default void moveTile(final Tile tile, final LevelSceneLayerType target) {
        final List<LevelScene.LevelSceneLayer> layers = getLayers();
        final Optional<LevelScene.LevelSceneLayer> targetLayer = layers.stream()
            .filter(layer -> layer.getType() == target)
            .findFirst();
        if (targetLayer.isEmpty()) {
            return;
        }
        final Tile[][] targetTiles = targetLayer.get().getTiles();
        for (final LevelScene.LevelSceneLayer layer : layers) {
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
        getLevelSceneEditorGrid().repaint();
    }

    /** Puts {@code to} in every cell of every layer, and of the import grid, holding {@code from}. */
    default void replaceTile(
        final Tile from,
        final Tile to
    ) {
        for (final LevelScene.LevelSceneLayer layer : getLayers()) {
            replaceTileIn(layer.getTiles(), from, to);
        }
        if (getImportGrid() != null) {
            replaceTileIn(getImportGrid(), from, to);
        }
        getLevelSceneEditorGrid().invalidateTile(to.getId());
        getLevelSceneEditorGrid().repaint();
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

    default void eraseTile(final Coordinates cell) {
        final int half = TILE_SPRITE_SIZE / 2;
        eraseAt(cell, of(cell.x() * TILE_SPRITE_SIZE + half, cell.y() * TILE_SPRITE_SIZE + half));
    }

    default boolean isOutsideTheScene(final Coordinates cell) {
        return isOutside(cell, getLevelSceneDimensions());
    }

    default boolean isOutside(
        final Coordinates cell,
        final LevelSceneDimensions dimensions
    ) {
        return cell.y() < 0 || cell.y() >= dimensions.rows() || cell.x() < 0 || cell.x() >= dimensions.columns();
    }

    default void paintTile(final Coordinates cell) {
        paintTile(cell, null);
    }

    default int countTileCellsOutside(final int tileId, final LevelSceneLayerType target) {
        int cells = 0;
        for (final LevelScene.LevelSceneLayer layer : getLayers()) {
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

    default String placedAt(final Coordinates lowerLeft) {
        return lowerLeft == null
            ? "  |  not placed yet"
            : "  |  set at col=" + lowerLeft.x() + " row=" + lowerLeft.y();
    }

    /** Where the rendering starter, a spawn point or the viewport top sits, by its lower-left cell; else empty. */
    default String placementNote(final VirtualObjectType type) {
        final Coordinates renderingStarter = getRenderingStarter();
        final Coordinates spawnPoint = type == TOAD_SPAWN_POINT ? getToadSpawnPoint() : getSpawnPoint();
        return switch (type.getCategory()) {
            case RENDERING_STARTER -> placedAt(renderingStarter);
            case SPAWN_POINT -> placedAt(spawnPoint == null ? null : spawnPoint.getOneBelow());
            case VIEWPORT_TOP -> placedAt(getViewportTop());
            case CARD, PLATFORM_BEHAVIOUR, PORTAL -> "";
        };
    }

    /**
     * Refreshes the rendering of a tile whose pixel data changed (e.g. after classification),
     * invalidating its cached image and repainting the grid.
     */
    default void refreshTile(final Tile tile) {
        final LevelSceneEditorGrid levelSceneEditorGrid = getLevelSceneEditorGrid();
        levelSceneEditorGrid.invalidateTile(tile.getId());
        levelSceneEditorGrid.repaint();
    }

    default boolean hasRenderingStarter() {
        return getRenderingStarter() != null;
    }

    default boolean hasSpawnPoint() {
        return getSpawnPoint() != null;
    }

    /** The spawn point's cells, upper first; empty while it is not placed. */
    default List<Coordinates> spawnPointCells() {
        final Coordinates spawnPoint = getSpawnPoint();
        if (spawnPoint == null) {
            return List.of();
        }
        return List.of(spawnPoint, spawnPoint.getOneBelow());
    }

    /** Toad's spawn point's cells, upper first; empty while it is not placed. */
    default List<Coordinates> toadSpawnPointCells() {
        final Coordinates toadSpawnPoint = getToadSpawnPoint();
        if (toadSpawnPoint == null) {
            return List.of();
        }
        return List.of(toadSpawnPoint, toadSpawnPoint.getOneBelow());
    }
}
