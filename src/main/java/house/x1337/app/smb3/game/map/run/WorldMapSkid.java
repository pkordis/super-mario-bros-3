package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;

/**
 * The player's skid back after a death: a straight line from where they stand to {@code target}, both axes at once,
 * over {@value #TICKS} ticks whatever the distance, landing exactly on the target. See kb/world-map-runtime.md, "The
 * skid back after a death".
 */
public final class WorldMapSkid {
    static final int TICKS = 32;

    private final Coordinates position;
    private final int startX;
    private final int startY;
    private final int distanceX;
    private final int distanceY;
    private int ticks;

    /**
     * @param position the player's position on the map, in pixels, which the skid moves
     * @param target   where the skid ends, in pixels
     */
    public WorldMapSkid(
        final Coordinates position,
        final Coordinates target
    ) {
        this.position = position;
        startX = position.x();
        startY = position.y();
        distanceX = target.x() - startX;
        distanceY = target.y() - startY;
    }

    public void tick() {
        if (isOver()) {
            return;
        }
        ticks++;
        position.add(
            startX + distanceX * ticks / TICKS - position.x(),
            startY + distanceY * ticks / TICKS - position.y()
        );
    }

    public boolean isOver() {
        return ticks == TICKS;
    }
}
