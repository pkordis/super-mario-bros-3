package house.x1337.app.smb3.game.player.map;

import lombok.Getter;

/**
 * The puff of smoke over the map player as a power-up from the inventory takes effect, in the frames of a cleared
 * Level's poof. See kb/inventory.md, "Using an item".
 */
@Getter
public final class WorldMapPowerUpPoof {
    private static final int[] FRAMES = {0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4};

    private int ticks;

    public void tick() {
        if (!isOver()) {
            ticks++;
        }
    }

    public boolean isOver() {
        return ticks >= FRAMES.length;
    }

    public int getFrame() {
        return FRAMES[Math.clamp(ticks, 0, FRAMES.length - 1)];
    }
}
