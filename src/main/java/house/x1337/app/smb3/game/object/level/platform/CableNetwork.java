package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.model.game.Coordinates;

import java.util.List;

/** The cable tiles of a level and the cogs at their ends. Pixels are level pixels; cells are tile columns and rows. */
public interface CableNetwork {
    /** The cable pixels drawn in {@code cell}; empty when it holds no cable tile. */
    List<Coordinates> cablePixelsIn(Coordinates cell);

    boolean isCogAt(Coordinates cell);
}
