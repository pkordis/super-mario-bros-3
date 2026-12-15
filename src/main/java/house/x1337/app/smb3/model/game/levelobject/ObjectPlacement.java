package house.x1337.app.smb3.model.game.levelobject;

import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import house.x1337.app.smb3.model.game.Coordinates;

import static house.x1337.app.smb3.model.game.Coordinates.of;

/**
 * An object stamp placed in a level scene, always on the tile grid: its stamp, the cell of its rendering starter part,
 * and the behavior given to it, {@code null} for none. See kb/editor.md, "Object placements".
 */
public record ObjectPlacement(
    String stampId,
    int column,
    int row,
    WoodenPlatformBehaviour behaviour
) {
    public Coordinates rendererCell() {
        return of(column, row);
    }

    /** The same placement moved by whole cells, keeping its behaviour: a scene resize moves everything together. */
    public ObjectPlacement movedBy(
        final int columns,
        final int rows
    ) {
        return new ObjectPlacement(stampId, column + columns, row + rows, behaviour);
    }

    public ObjectPlacement withBehaviour(final WoodenPlatformBehaviour newBehaviour) {
        return new ObjectPlacement(stampId, column, row, newBehaviour);
    }
}
