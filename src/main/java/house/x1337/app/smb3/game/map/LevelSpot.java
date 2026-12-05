package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.model.game.Coordinates;

/** A place on a world map that can hold a Level; only a numbered level tile's Level takes a number other than 0. */
public record LevelSpot(LevelAnchor anchor, Coordinates cell, boolean numbered) {
    public String describe() {
        return anchor.getLabel() + " at col=" + cell.x() + " row=" + cell.y();
    }
}
