package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.game.level.portal.PortalPlacementRules;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;

/**
 * A warp note block on the Interactive Objects layer comes with its own In warp portal on the same cell. The portal
 * lives as long as its block: whatever takes the block off its cell takes the portal with it.
 */
public interface WarpNoteBlockCapabilities extends PortalPlacementRules {
    List<LevelSceneLayer> getLayers();
    List<Portal> getPortals();

    default boolean isWarpNoteBlock(final Tile tile) {
        return tile != null && tile.getType() == OBJECT_INTERACTIVE_SINGLE
            && getBean(LevelObjectService.class).isWarpNoteBlock(tile);
    }

    /** Removes every block-bound warp portal whose cell no longer holds a warp note block. */
    default void dropDetachedWarpPortals() {
        if (getPortals().stream().noneMatch(this::isBlockBound)) {
            return;
        }
        final Tile[][] tiles = interactiveObjectsTiles();
        getPortals().removeIf(portal -> isBlockBound(portal) && !holdsWarpNoteBlock(tiles, portal.getCoordinates()));
    }

    private Tile[][] interactiveObjectsTiles() {
        final List<LevelSceneLayer> layers = getLayers();
        if (layers == null) {
            return null;
        }
        return layers.stream()
            .filter(layer -> layer.getType() == INTERACTIVE_OBJECTS)
            .findFirst()
            .map(LevelSceneLayer::getTiles)
            .orElse(null);
    }

    private boolean holdsWarpNoteBlock(final Tile[][] tiles, final Coordinates cell) {
        if (tiles == null || cell == null || cell.y() < 0 || cell.y() >= tiles.length) {
            return false;
        }
        final Tile[] row = tiles[cell.y()];
        return row != null && cell.x() >= 0 && cell.x() < row.length && isWarpNoteBlock(row[cell.x()]);
    }
}
