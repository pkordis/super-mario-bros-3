package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;

/** What the player walks on: the cells a step can cross, and the cells that cannot be passed through yet. */
public interface WorldMapGround {
    boolean blocksPassage(Coordinates cell);
    boolean isOnTheMap(Coordinates cell);
    boolean isWalkable(Coordinates cell);
}
