package house.x1337.app.smb3.model.game.enemy;

import house.x1337.app.smb3.model.game.Coordinates;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floorDiv;

/**
 * An enemy placed in a level scene: its stamp, and the top-left pixel of the cell its rendering starter part is on,
 * in level pixels. A pixel inside a cell is moved to that cell's top-left, so a placement is always on the grid. The
 * editor draws the enemy there and the game spawns it there. See kb/editor.md, "Enemy placements".
 */
public record EnemyPlacement(
    String stampId,
    int x,
    int y
) {
    public EnemyPlacement {
        x = floorDiv(x, TILE_SPRITE_SIZE) * TILE_SPRITE_SIZE;
        y = floorDiv(y, TILE_SPRITE_SIZE) * TILE_SPRITE_SIZE;
    }

    public Coordinates rendererCell() {
        return of(x / TILE_SPRITE_SIZE, y / TILE_SPRITE_SIZE);
    }

    public EnemyPlacement movedBy(final int columns, final int rows) {
        return new EnemyPlacement(stampId, x + columns * TILE_SPRITE_SIZE, y + rows * TILE_SPRITE_SIZE);
    }
}
