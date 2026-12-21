package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.IN_AND_OUT;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.TileType.PIPE_TERMINATION_PART;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;

/**
 * Where a portal may go. The editor checks these before it places a portal, and the runtime checks them again
 * because the pipe under a portal can be erased after the portal was placed.
 *
 * <p>Every portal must fit inside the scene and overlap no other portal. A pipe portal marks a pipe as one that can
 * be entered, so it must also cover lip tiles only: every cell over a {@code PIPE_TERMINATION_PART} tile on the static
 * environment layer. A warp or door portal goes anywhere; see kb/portals.md, "Placement rules".
 */
public interface PortalPlacementRules {
    String DOOR_OFF_GRID = "The door portal must fit inside the scene.";
    String DOOR_OVERLAPS_ANOTHER_PORTAL = "The door portal overlaps another portal.";
    String OFF_GRID = "The pipe portal must fit inside the scene.";
    String NOT_OVER_PIPE_TERMINATION = "Every cell of the pipe portal must be over a pipe termination tile.";
    String OVERLAPS_ANOTHER_PORTAL = "The pipe portal overlaps another pipe portal.";
    String WARP_OFF_GRID = "The warp portal must fit inside the scene.";
    String WARP_OVERLAPS_ANOTHER_PORTAL = "The warp portal overlaps another portal.";

    /**
     * @param dimensions the scene's size
     * @param type       the kind of portal
     * @param anchor     the anchor cell: its leftmost column and its lowest row
     * @return {@code true} when every cell of the portal is inside the scene
     */
    static boolean fitsInside(
        final LevelSceneDimensions dimensions,
        final VirtualObjectType type,
        final Coordinates anchor
    ) {
        if (dimensions == null || type == null) {
            return false;
        }
        final int topRow = anchor.y() - type.getRows() + 1;
        final int lastColumn = anchor.x() + type.getColumns() - 1;
        return topRow >= 0 && anchor.y() < dimensions.rows() && anchor.x() >= 0 && lastColumn < dimensions.columns();
    }

    /**
     * @param staticEnvironmentTiles the static environment layer's tiles, indexed {@code [row][column]}
     * @param portal                 the portal to check
     * @return {@code true} when every cell of the portal holds a {@code PIPE_TERMINATION_PART} tile; a cell off the
     *     grid, or holding any other tile, fails
     */
    static boolean isOverPipeTermination(final Tile[][] staticEnvironmentTiles, final Portal portal) {
        if (staticEnvironmentTiles == null || portal.getVirtualObjectType() == null) {
            return false;
        }
        for (final Coordinates cell : portal.cells()) {
            if (!isPipeTermination(staticEnvironmentTiles, cell)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param existing  the portals already on the scene; the candidate itself (same id) is ignored
     * @param candidate the portal to check
     * @return {@code true} when the candidate shares a cell with any other portal
     */
    static boolean overlapsAny(final List<Portal> existing, final Portal candidate) {
        if (existing == null) {
            return false;
        }
        for (final Portal portal : existing) {
            if (!Objects.equals(portal.getId(), candidate.getId()) && portal.overlaps(candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Runs every rule that applies to the candidate's kind in turn: a pipe portal must also sit on a pipe's lip.
     *
     * @param dimensions             the scene's size
     * @param staticEnvironmentTiles the static environment layer's tiles
     * @param existing               the portals already on the scene
     * @param candidate              the portal to place
     * @return the first rule broken, as a sentence the editor can show; empty when the placement is allowed
     */
    default Optional<String> validate(
        final LevelSceneDimensions dimensions,
        final Tile[][] staticEnvironmentTiles,
        final List<Portal> existing,
        final Portal candidate
    ) {
        final VirtualObjectType type = candidate.getVirtualObjectType();
        final boolean pipe = type != null && type.isPipe();
        if (!fitsInside(dimensions, type, candidate.getCoordinates())) {
            return Optional.of(pipe ? OFF_GRID : type == DOOR ? DOOR_OFF_GRID : WARP_OFF_GRID);
        }
        if (pipe && !isOverPipeTermination(staticEnvironmentTiles, candidate)) {
            return Optional.of(NOT_OVER_PIPE_TERMINATION);
        }
        if (overlapsAny(existing, candidate)) {
            if (pipe) {
                return Optional.of(OVERLAPS_ANOTHER_PORTAL);
            }
            return Optional.of(type == DOOR ? DOOR_OVERLAPS_ANOTHER_PORTAL : WARP_OVERLAPS_ANOTHER_PORTAL);
        }
        return Optional.empty();
    }

    /** @return the types the author may give a portal of this kind placed from the palette */
    default List<PortalType> offeredTypes(final VirtualObjectType type) {
        return type.isPipe() || type == DOOR ? List.of(IN, OUT, IN_AND_OUT) : List.of(OUT, IN_AND_OUT);
    }

    /** Whether the portal is a warp note block's own way in, which lives and goes with its block. */
    default boolean isBlockBound(final Portal portal) {
        return portal.getVirtualObjectType() == PORTAL_WARP && portal.getType() == IN;
    }

    private static boolean isPipeTermination(final Tile[][] tiles, final Coordinates cell) {
        if (cell.y() < 0 || cell.y() >= tiles.length) {
            return false;
        }
        final Tile[] row = tiles[cell.y()];
        if (row == null || cell.x() < 0 || cell.x() >= row.length) {
            return false;
        }
        final Tile tile = row[cell.x()];
        return tile != null && tile.isOfType(PIPE_TERMINATION_PART);
    }
}
