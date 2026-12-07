package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;

/** What the brothers march on: the cells a leg can cross, and what the cell a leg lands on is to them. */
public interface WorldMapPatrolGround {
    boolean isWalkable(Coordinates cell);
    BrotherLanding brotherLandingOn(Coordinates cell);
}
