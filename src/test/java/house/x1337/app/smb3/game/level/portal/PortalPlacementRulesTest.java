package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.IN_AND_OUT;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.TileType.PIPE_BODY_PART;
import static house.x1337.app.smb3.enumeration.TileType.PIPE_TERMINATION_PART;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_HORIZONTAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_VERTICAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.DOOR_OFF_GRID;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.DOOR_OVERLAPS_ANOTHER_PORTAL;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.NOT_OVER_PIPE_TERMINATION;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.OFF_GRID;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.OVERLAPS_ANOTHER_PORTAL;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.WARP_OFF_GRID;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.WARP_OVERLAPS_ANOTHER_PORTAL;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.fitsInside;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.isOverPipeTermination;
import static house.x1337.app.smb3.game.level.portal.PortalPlacementRules.overlapsAny;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A portal must sit inside the scene and not overlap another portal; a pipe portal must also cover pipe lip tiles only.
 */
class PortalPlacementRulesTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 8;
    private static final LevelSceneDimensions DIMENSIONS = new LevelSceneDimensions(COLUMNS, ROWS);

    private final PortalPlacementRules rules = new PortalPlacementRules() { };

    private Tile[][] staticEnvironment;

    @BeforeEach
    void prepare() {
        staticEnvironment = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : staticEnvironment) {
            Arrays.fill(row, NULL_TILE);
        }
    }

    @Test
    @DisplayName("A portal must fit inside the scene on every edge")
    void fitsInsideTheScene() {
        // Execute & Verify
        assertThat(fitsInside(DIMENSIONS, PORTAL_VERTICAL, of(2, 0)))
            .as("A vertical portal anchored on row 0 pokes above the top")
            .isFalse();
        assertThat(fitsInside(DIMENSIONS, PORTAL_VERTICAL, of(2, 1))).isTrue();
        assertThat(fitsInside(DIMENSIONS, PORTAL_HORIZONTAL, of(COLUMNS - 1, 3)))
            .as("A horizontal portal on the last column pokes past the right edge")
            .isFalse();
        assertThat(fitsInside(DIMENSIONS, PORTAL_HORIZONTAL, of(COLUMNS - 2, 3))).isTrue();
        assertThat(fitsInside(DIMENSIONS, PORTAL_HORIZONTAL, of(2, ROWS)))
            .as("Below the bottom")
            .isFalse();
        assertThat(fitsInside(DIMENSIONS, PORTAL_HORIZONTAL, of(2, ROWS - 1))).isTrue();
        assertThat(fitsInside(DIMENSIONS, PORTAL_HORIZONTAL, of(-1, 3)))
            .as("Left of the scene")
            .isFalse();
        assertThat(fitsInside(DIMENSIONS, null, of(2, 3))).as("No type, no fit").isFalse();
    }

    @Test
    @DisplayName("A portal is accepted when every cell is over a pipe termination tile")
    void acceptedOverPipeTermination() {
        // Prepare
        paint(3, 2, PIPE_TERMINATION_PART);
        paint(3, 3, PIPE_TERMINATION_PART);
        paint(2, 5, PIPE_TERMINATION_PART);
        paint(3, 5, PIPE_TERMINATION_PART);

        // Execute & Verify
        assertThat(isOverPipeTermination(staticEnvironment, portal(PORTAL_HORIZONTAL, 3, 2))).isTrue();
        assertThat(isOverPipeTermination(staticEnvironment, portal(PORTAL_VERTICAL, 3, 5))).isTrue();
    }

    @Test
    @DisplayName("A portal is refused when any cell is over pipe body, solid ground or nothing")
    void refusedOverAnythingElse() {
        // Prepare - the anchor is a lip tile each time, the second cell is not
        paint(1, 0, PIPE_TERMINATION_PART);
        paint(1, 1, PIPE_BODY_PART);
        paint(3, 0, PIPE_TERMINATION_PART);
        paint(3, 1, SOLID);
        paint(5, 0, PIPE_TERMINATION_PART);

        // Execute & Verify
        assertThat(isOverPipeTermination(staticEnvironment, portal(PORTAL_HORIZONTAL, 1, 0)))
            .as("Pipe body is not a lip")
            .isFalse();
        assertThat(isOverPipeTermination(staticEnvironment, portal(PORTAL_HORIZONTAL, 3, 0))).isFalse();
        assertThat(isOverPipeTermination(staticEnvironment, portal(PORTAL_HORIZONTAL, 5, 0)))
            .as("NULL_TILE next to the lip")
            .isFalse();
    }

    @Test
    @DisplayName("A portal partly off the grid is never over pipe termination tiles")
    void offGridCellIsNotOverPipeTermination() {
        // Prepare
        paint(0, 4, PIPE_TERMINATION_PART);

        // Execute & Verify
        assertThat(isOverPipeTermination(staticEnvironment, portal(PORTAL_VERTICAL, 0, 4))).isFalse();
    }

    @Test
    @DisplayName("Overlap is checked against every other portal but never against the candidate itself")
    void overlapsAnyOtherPortal() {
        // Prepare
        final Portal existing = portal(PORTAL_HORIZONTAL, 3, 2);
        final Portal overlapping = portal(PORTAL_VERTICAL, 3, 3);
        final Portal apart = portal(PORTAL_HORIZONTAL, 3, 4);

        // Execute & Verify
        assertThat(overlapsAny(List.of(existing), overlapping)).isTrue();
        assertThat(overlapsAny(List.of(existing), apart)).isFalse();
        assertThat(overlapsAny(List.of(existing), existing)).as("A portal does not overlap itself").isFalse();
        assertThat(overlapsAny(null, apart)).isFalse();
    }

    @Test
    @DisplayName("Validation reports the first broken rule, or nothing when the placement is allowed")
    void validateReportsTheFirstBrokenRule() {
        // Prepare
        paint(3, 2, PIPE_TERMINATION_PART);
        paint(3, 3, PIPE_TERMINATION_PART);
        paint(3, 4, PIPE_TERMINATION_PART);
        final Portal placed = portal(PORTAL_HORIZONTAL, 3, 2);
        final List<Portal> existing = List.of(placed);

        // Execute & Verify
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(), portal(PORTAL_VERTICAL, 0, 2)))
            .contains(OFF_GRID);
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(), portal(PORTAL_HORIZONTAL, 1, 2)))
            .contains(NOT_OVER_PIPE_TERMINATION);
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, existing, portal(PORTAL_HORIZONTAL, 3, 3)))
            .contains(OVERLAPS_ANOTHER_PORTAL);
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(), placed)).isEmpty();
    }

    @Test
    @DisplayName("A warp portal goes anywhere inside the scene, with no pipe lip under it")
    void aWarpPortalNeedsNoPipeLip() {
        // Prepare
        final Portal placed = portal(PORTAL_HORIZONTAL, 3, 2);
        paint(3, 2, PIPE_TERMINATION_PART);
        paint(3, 3, PIPE_TERMINATION_PART);

        // Execute & Verify
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(placed), portal(PORTAL_WARP, 0, 0)))
            .as("Over nothing at all")
            .isEmpty();
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(), portal(PORTAL_WARP, ROWS, 0)))
            .contains(WARP_OFF_GRID);
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(placed), portal(PORTAL_WARP, 3, 3)))
            .contains(WARP_OVERLAPS_ANOTHER_PORTAL);
    }

    @Test
    @DisplayName("A door portal goes anywhere inside the scene, may be every type, and is worded as a door")
    void aDoorPortalNeedsNoPipeLip() {
        // Prepare
        final Portal placed = portal(PORTAL_HORIZONTAL, 3, 2);

        // Execute & Verify
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(placed), portal(DOOR, 5, 0)))
            .as("Over nothing at all")
            .isEmpty();
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(), portal(DOOR, 0, 0)))
            .as("Its top cell is above the scene")
            .contains(DOOR_OFF_GRID);
        assertThat(rules.validate(DIMENSIONS, staticEnvironment, List.of(placed), portal(DOOR, 3, 3)))
            .contains(DOOR_OVERLAPS_ANOTHER_PORTAL);
        assertThat(rules.offeredTypes(DOOR)).containsExactly(IN, OUT, IN_AND_OUT);
    }

    @Test
    @DisplayName("A pipe portal is offered every type, a warp portal from the palette only Out and In and Out")
    void offersTypesByKind() {
        // Execute & Verify
        assertThat(rules.offeredTypes(PORTAL_HORIZONTAL)).containsExactly(IN, OUT, IN_AND_OUT);
        assertThat(rules.offeredTypes(PORTAL_VERTICAL)).containsExactly(IN, OUT, IN_AND_OUT);
        assertThat(rules.offeredTypes(PORTAL_WARP)).containsExactly(OUT, IN_AND_OUT);
    }

    @Test
    @DisplayName("Only an In warp portal is bound to a block")
    void onlyAnInWarpPortalIsBlockBound() {
        // Prepare
        final Portal bound = portal(PORTAL_WARP, 3, 2);
        final Portal exit = portal(PORTAL_WARP, 3, 2);
        exit.setType(OUT);
        final Portal pipe = portal(PORTAL_HORIZONTAL, 3, 2);

        // Execute & Verify
        assertThat(rules.isBlockBound(bound)).isTrue();
        assertThat(rules.isBlockBound(exit)).isFalse();
        assertThat(rules.isBlockBound(pipe)).isFalse();
    }

    private void paint(final int row, final int column, final TileType type) {
        staticEnvironment[row][column] = Tile.builder().id(100 + row * COLUMNS + column).type(type).build();
    }

    private static Portal portal(final VirtualObjectType type, final int row, final int column) {
        return Portal.builder()
            .type(IN)
            .virtualObjectType(type)
            .coordinates(of(column, row))
            .build();
    }
}
