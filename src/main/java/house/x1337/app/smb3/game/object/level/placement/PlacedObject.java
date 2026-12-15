package house.x1337.app.smb3.game.object.level.placement;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * A placement the spawner streams, and whether its object is out in the level.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public final class PlacedObject extends PlacedEntity {
    private final ObjectStamp stamp;
    private final ObjectPlacement placement;

    public PlacedObject(
        final ObjectStamp stamp,
        final ObjectPlacement placement,
        final Coordinates coordinates
    ) {
        super(coordinates);
        this.stamp = stamp;
        this.placement = placement;
    }
}
