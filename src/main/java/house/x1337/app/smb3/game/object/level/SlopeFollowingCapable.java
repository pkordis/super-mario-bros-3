package house.x1337.app.smb3.game.object.level;

import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;

/**
 * The terrain probes of an object a tile wide that moves along the ground: it lands on flat ground and on ramps,
 * climbs a ramp and follows it down, and turns at walls. The ground walking enemies and the walking power-ups share
 * it. See {@code kb/slopes.md}, "Enemies and power-ups on a slope".
 *
 * <p>A floor is only detected while the object's tracked Y is less than {@value #FLOOR_DETECTION_DEPTH_LIMIT_PIXELS}
 * pixels into its tile row; see {@code kb/dynamic-entities.md}, the section on the floor-depth limit.
 */
public interface SlopeFollowingCapable extends GameEngineAware {
    int FLOOR_DETECTION_DEPTH_LIMIT_PIXELS = 4;
    int MIN_SLOPE_STICK_PIXELS = 2;

    /**
     * @param drawPosition where the object is about to be drawn
     * @return how far below that position to draw it, so that it glides along a slope; 0 while carried, as it is then
     *         drawn with its carrier
     */
    default double slopeDrawOffsetPixels(final PixelPosition drawPosition) {
        if (this instanceof final CarriableLevelObject carriable && carriable.isCarried()) {
            return 0;
        }
        return getCollisionGrid().findSlopeDrawOffset(
            drawPosition.x() + TILE_SPRITE_SIZE / 2.0,
            drawPosition.y() + TILE_SPRITE_SIZE
        );
    }
}
