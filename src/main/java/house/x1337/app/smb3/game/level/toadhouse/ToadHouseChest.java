package house.x1337.app.smb3.game.level.toadhouse;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;

/**
 * A Toad House chest, two tiles by two, by its upper-left cell.
 *
 * @param number the chest's place from the left, 0 first
 */
public record ToadHouseChest(int number, int column, int row) {
    public static final int SIZE_PIXELS = 2 * TILE_SPRITE_SIZE;

    public double left() {
        return column * TILE_SPRITE_SIZE;
    }

    public double top() {
        return row * TILE_SPRITE_SIZE;
    }

    /** @return whether the point, in level pixels, is in front of the chest */
    public boolean contains(
        final double x,
        final double y
    ) {
        return x >= left() && x < left() + SIZE_PIXELS && y >= top() && y < top() + SIZE_PIXELS;
    }
}
