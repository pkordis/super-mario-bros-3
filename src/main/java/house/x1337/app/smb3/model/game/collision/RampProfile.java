package house.x1337.app.smb3.model.game.collision;

import house.x1337.app.smb3.annotation.GameEnum;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.lang.Math.abs;
import static java.lang.Math.floorMod;

/**
 * The walkable surface of a ramp tile. Each shape gives the depth of its straight ramp line at the tile's left and
 * right edge, which drawing follows, and for each pixel column how many pixels below the tile's top the surface lies,
 * which the physics uses. A ceiling ramp's underside has the same depths. See {@code kb/slopes.md}, "Ramp shape" and
 * "Ceiling ramps".
 *
 * <p>Pulls and walk speeds are in sixteenths of a pixel per frame. A positive pull points to the right.
 */
@GameEnum
public enum RampProfile {
    GENTLE_FALLING_HIGH,
    GENTLE_FALLING_LOW,
    GENTLE_RISING_HIGH,
    GENTLE_RISING_LOW,
    STEEP_FALLING,
    STEEP_RISING;

    static final int GENTLE_DOWNHILL_WALK_ANIMATION_RATE = 96;
    static final int GENTLE_ENEMY_UPHILL_WALK_SPEED = 6;
    static final int GENTLE_PLAYER_PULL = 2;
    static final int GENTLE_UPHILL_WALK_ANIMATION_RATE = 192;
    static final int STEEP_DOWNHILL_WALK_ANIMATION_RATE = 64;
    static final int STEEP_ENEMY_UPHILL_WALK_SPEED = 5;
    static final int STEEP_PLAYER_PULL = 3;
    static final int STEEP_UPHILL_WALK_ANIMATION_RATE = 255;

    private int leftEdgeDepth;
    private int rightEdgeDepth;
    private int[] surfaceDepths;

    public int surfaceDepthAt(final int column) {
        return surfaceDepths[floorMod(column, TILE_SPRITE_SIZE)];
    }

    /**
     * @param column the pixel column, in level pixels or within the tile
     * @param row    the pixel row, in level pixels or within the tile
     * @return whether that pixel is at or below the surface
     */
    public boolean isSolidAt(
        final int column,
        final int row
    ) {
        return floorMod(row, TILE_SPRITE_SIZE) >= surfaceDepthAt(column);
    }

    /**
     * The same test for a ceiling ramp, whose underside follows the surface depths.
     *
     * @return whether that pixel is at or above the underside
     */
    public boolean isCeilingSolidAt(
        final int column,
        final int row
    ) {
        return floorMod(row, TILE_SPRITE_SIZE) <= surfaceDepthAt(column);
    }

    public boolean risesToTheRight() {
        return leftEdgeDepth > rightEdgeDepth;
    }

    public boolean isSteep() {
        return abs(leftEdgeDepth - rightEdgeDepth) == TILE_SPRITE_SIZE;
    }

    public boolean isUphillFor(final boolean movingRight) {
        return risesToTheRight() == movingRight;
    }

    /**
     * @param columnInTile the horizontal position within the tile, in pixels with the fraction, from 0 to 16
     * @return the depth of the straight ramp line there
     */
    public double idealSurfaceDepthAt(final double columnInTile) {
        return leftEdgeDepth + (rightEdgeDepth - leftEdgeDepth) * columnInTile / TILE_SPRITE_SIZE;
    }

    /**
     * @return how hard the slope pulls a player downhill, signed by the downhill direction
     */
    public int playerPull() {
        final int pull = isSteep() ? STEEP_PLAYER_PULL : GENTLE_PLAYER_PULL;
        return risesToTheRight() ? -pull : pull;
    }

    public int enemyUphillWalkSpeed() {
        return isSteep() ? STEEP_ENEMY_UPHILL_WALK_SPEED : GENTLE_ENEMY_UPHILL_WALK_SPEED;
    }

    /**
     * @return how fast an enemy walking that way steps through its walk cycle, in 256ths of a step per tick
     */
    public int enemyWalkAnimationRate(final boolean movingRight) {
        if (isUphillFor(movingRight)) {
            return isSteep() ? STEEP_UPHILL_WALK_ANIMATION_RATE : GENTLE_UPHILL_WALK_ANIMATION_RATE;
        }
        return isSteep() ? STEEP_DOWNHILL_WALK_ANIMATION_RATE : GENTLE_DOWNHILL_WALK_ANIMATION_RATE;
    }
}
