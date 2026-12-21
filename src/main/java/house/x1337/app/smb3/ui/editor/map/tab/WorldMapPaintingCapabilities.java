package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;

/**
 * Painting the armed tile on the active world map layer and erasing tiles and NPCs, on the layer their type owns and
 * only while it shows. Taking away what holds a Level asks first.
 */
public interface WorldMapPaintingCapabilities extends WorldMapLevelCapabilities {
    default boolean canPaintSelectedTile() {
        final Tile tile = getPaletteSelectionService().getSelectedTile();
        return tile != null
            && tile.getType() != null
            && tile.getType().isPaintableOnWorldMapLayer(getActiveLayerType())
            && getActiveLayer().isVisible();
    }

    default void paintAt(final Coordinates cell) {
        if (isOutsideTheMap(cell) || !canPaintSelectedTile()) {
            return;
        }
        final Tile[][] tiles = getActiveLayer().getTiles();
        final Tile selected = getPaletteSelectionService().getSelectedTile();
        if (tiles[cell.y()][cell.x()] != selected && !releaseTileLevel(cell)) {
            return;
        }
        final boolean newToadHouse = tiles[cell.y()][cell.x()] != selected && selected.getType() == MAP_TOAD_HOUSE;
        tiles[cell.y()][cell.x()] = selected;
        getGrid().repaintCell(cell);
        // A new Toad House asks at once what its chests give
        if (newToadHouse && getActiveLayerType() == PATHS_AND_LEVELS && this instanceof final WorldMapEditorTab tab) {
            levelEditing().openWindow(tab, new LevelSpot(TILE, cell, false, true));
        }
    }

    default void eraseAt(final Coordinates cell) {
        if (isOutsideTheMap(cell) || !getActiveLayer().isVisible()) {
            return;
        }
        final Tile[][] tiles = getActiveLayer().getTiles();
        if (tiles[cell.y()][cell.x()] == null || tiles[cell.y()][cell.x()] == NULL_TILE || !releaseTileLevel(cell)) {
            return;
        }
        tiles[cell.y()][cell.x()] = NULL_TILE;
        getGrid().repaintCell(cell);
    }

    /** Removes the NPC whose box holds {@code levelPixel} on the active NPC layer, or else empties the cell. */
    default void eraseAt(final Coordinates cell, final Coordinates levelPixel) {
        final Optional<EnemyPlacement> enemy = isNpcLayerActive() ? findEnemyAt(levelPixel) : Optional.empty();
        if (enemy.isPresent()) {
            if (releaseLevel(NPC, enemy.get().rendererCell()) && removeEnemyAt(levelPixel)) {
                moveLock(enemy.get().rendererCell(), null);
                getGrid().repaint();
            }
            return;
        }
        eraseAt(cell);
    }

    private boolean releaseTileLevel(final Coordinates cell) {
        return getActiveLayerType() != PATHS_AND_LEVELS || releaseLevel(TILE, cell);
    }
}
