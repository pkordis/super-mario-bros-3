package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.area.MovingAreaMeshes;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;

/**
 * How much of a door portal's frame its door tiles fill. The door tiles are the tiles painted in the portal's cells on
 * any layer but the air and the NPCs; the coverage is the pixel rows of the frame they cover where they are drawn now.
 * A door tile inside a moving area, on a layer it carries, is drawn that area's offset lower, so a door going up and
 * down with the area fills its fixed frame only part of the time. A door is open at {@value #OPEN_COVERAGE_PIXELS} of its {@value #FRAME_PIXELS} rows or more. See kb/portals.md, "Runtime: doors".
 */
public final class DoorFrameCoverage {
    public static final int FRAME_PIXELS = 2 * TILE_SPRITE_SIZE;
    public static final int OPEN_COVERAGE_PIXELS = 27;
    private static final int SEARCH_ROWS = 4;
    private static final Set<LevelSceneLayerType> DOOR_LAYERS = Set.of(
        DECORATIONS_AIR,
        DECORATIONS_LAND,
        INTERACTIVE_OBJECTS,
        STATIC_ENVIRONMENT
    );

    private final MovingAreaMeshes movingAreaMeshes = new MovingAreaMeshes();

    /** Whether enough of the door shows inside the portal's frame for the player to go through it. */
    public boolean isOpen(final LevelScene scene, final Portal door, final MovingArea area, final int offset) {
        return coveredPixels(scene, door, area, offset) >= OPEN_COVERAGE_PIXELS;
    }

    /**
     * @param area   the scene's moving area, or {@code null}
     * @param offset how far below where it is drawn the moving area is now, in pixels
     * @return how many of the frame's pixel rows a door tile covers
     */
    public int coveredPixels(final LevelScene scene, final Portal door, final MovingArea area, final int offset) {
        final int column = door.getCoordinates().x();
        final int frameTop = door.getTopRow() * TILE_SPRITE_SIZE;
        final boolean[] covered = new boolean[FRAME_PIXELS];
        final List<LevelScene.LevelSceneLayer> layers = scene.getLayersBottomToTop();
        if (layers == null) {
            return 0;
        }
        for (final LevelScene.LevelSceneLayer layer : layers) {
            final Tile[][] tiles = layer.getTiles();
            if (tiles == null || !DOOR_LAYERS.contains(layer.getType())) {
                continue;
            }
            final Set<Integer> doorTileIds = doorTileIdsIn(tiles, door);
            for (int row = door.getTopRow() - SEARCH_ROWS; row <= door.getCoordinates().y() + SEARCH_ROWS; row++) {
                if (!doorTileIds.contains(tileIdAt(tiles, row, column))) {
                    continue;
                }
                final boolean moves = area != null && area.covers(column, row)
                    && movingAreaMeshes.moves(layer.getType());
                final int tileTop = row * TILE_SPRITE_SIZE + (moves ? offset : 0);
                for (int y = tileTop; y < tileTop + TILE_SPRITE_SIZE; y++) {
                    if (y >= frameTop && y < frameTop + FRAME_PIXELS) {
                        covered[y - frameTop] = true;
                    }
                }
            }
        }
        int count = 0;
        for (final boolean pixel : covered) {
            if (pixel) {
                count++;
            }
        }
        return count;
    }

    /** The ids of the drawn tiles in the portal's own cells. */
    private Set<Integer> doorTileIdsIn(final Tile[][] tiles, final Portal door) {
        final Set<Integer> ids = new HashSet<>();
        for (int row = door.getTopRow(); row <= door.getCoordinates().y(); row++) {
            final Tile tile = tileAt(tiles, row, door.getCoordinates().x());
            if (tile != null && tile.isRenderable()) {
                ids.add(tile.getId());
            }
        }
        return ids;
    }

    private Integer tileIdAt(final Tile[][] tiles, final int row, final int column) {
        final Tile tile = tileAt(tiles, row, column);
        return tile == null || !tile.isRenderable() ? null : tile.getId();
    }

    private Tile tileAt(final Tile[][] tiles, final int row, final int column) {
        if (row < 0 || row >= tiles.length || tiles[row] == null || column < 0 || column >= tiles[row].length) {
            return null;
        }
        return tiles[row][column];
    }
}
