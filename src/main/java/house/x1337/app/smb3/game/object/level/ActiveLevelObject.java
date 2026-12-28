package house.x1337.app.smb3.game.object.level;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import java.util.OptionalDouble;
import java.util.OptionalInt;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ITEM_REWARD;
import static house.x1337.app.smb3.model.game.WorldOffset.of;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;
import static java.lang.Math.max;

/**
 * A dynamic, self-moving level entity (rewards, and — in future — enemies and projectiles) that
 * advances every simulation tick and can collide with the scene's players.
 *
 * <p>Collision is expressed purely as box overlap in sprite-pixel space: an object exposes its
 * collision box via {@link #getBounds()}, a player exposes its hitbox via
 * {@code LevelScenePlayer.getObjectCollisionBounds()} (computed once per tick, not per object),
 * and the two are tested with {@link #intersects(AxisAlignedBoundingBox)}. A broad-phase ({@code ActiveObjectGrid})
 * narrows candidate pairs before that test so the cost stays bounded as the number of active
 * objects grows.
 *
 * <p>This is intentionally separate from the static terrain {@code CollisionGrid}: that resolves
 * the player against fixed, tile-aligned solids, whereas this concerns moving-object overlap.
 */
public interface ActiveLevelObject extends LevelObject, SlopeFollowingCapable, GameEngineAware {
    double FALLEN_OUT_OF_THE_LEVEL_Y_PIXELS = 512;
    int BODY_SIZE_PIXELS = TILE_SPRITE_SIZE;
    int GRAVITY_FIXED_POINT = 3;
    int MAX_FALL_FIXED_POINT = 64;

    PixelPosition getPosition();
    FixedPointVelocity getVelocity();
    Dimensions getSpriteDimensions();
    AxisAlignedBoundingBox getBounds();
    Geometry getSpriteGeometry();
    void setSpriteGeometry(Geometry spriteGeometry);
    void setVelocity(FixedPointVelocity velocity);
    void onCollisionWith(LevelScenePlayer player);

    default boolean resolvesDirectionalPlayerCollision() {
        return false;
    }

    default float getBaseDepth() {
        return 0f;
    }

    default double getStompReferenceTop() {
        return getBounds().top();
    }

    default boolean canBeStomped() {
        return true;
    }

    default boolean isGrounded() {
        return false;
    }

    default void onSlidInto(final LevelScenePlayer player) {
        onPlayerOverlap(player);
    }

    /** What touching it does to a player made invincible by a star: nothing unless the object can be killed. */
    default void onStruckByInvinciblePlayer(final LevelScenePlayer player) {
        onPlayerOverlap(player);
    }

    default boolean bouncesOffOtherObjects() {
        return false;
    }

    default void onSideCollisionWith(final ActiveLevelObject other) {
        // Do nothing
    }

    default boolean isKickedHazard() {
        return false;
    }

    default void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        // Do nothing: not everything a shell can roll through is killable by it.
    }

    default void onKickedInto(final ActiveLevelObject other) {
        // Do nothing
    }

    default boolean isKilledByRammedObject() {
        return true;
    }

    default boolean isCarriedHazard() {
        return false;
    }

    default void onCarriedInto(final ActiveLevelObject other) {
        // Do nothing
    }

    default void expire() {
        // Do nothing: an object with no expiry of its own has nothing to retire.
    }

    default boolean isExpired() {
        return false;
    }

    default void moveHorizontally() {
        // Do nothing
    }

    default void moveVertically() {
        // Do nothing
    }

    default boolean hasLeftTheLevelSideways() {
        final double left = getPosition().x();
        final double right = left + getSpriteDimensions().width() / PIXELS_TO_GAME_UNITS;
        final double levelWidthPixels = (double) getLevelScene().getDimensions().columns() * TILE_SPRITE_SIZE;
        return right <= 0 || left >= levelWidthPixels;
    }

    default boolean hasFallenBelowTheLevel() {
        final double levelHeightPixels = (double) getLevelScene().getDimensions().rows() * TILE_SPRITE_SIZE;
        return getPosition().y() >= Math.max(FALLEN_OUT_OF_THE_LEVEL_Y_PIXELS, levelHeightPixels);
    }

    default boolean intersects(final AxisAlignedBoundingBox playerBounds) {
        return getBounds().intersects(playerBounds);
    }

    default void detach() {
        final Geometry spriteGeometry = getSpriteGeometry();
        if (spriteGeometry != null) {
            getGameEngine()
                .getRootNode()
                .detachChild(spriteGeometry);
        }
    }

    default WorldOffset getCurrentWorldOffset() {
        final PixelPosition position = getPosition();
        final int rows = getGameEngine().getLevelScene().getDimensions().rows();
        final float worldX = (float) (position.x() / TILE_SPRITE_SIZE);
        final float topEdgeWorldY = (rows - 1)
            - (float) (position.y() / TILE_SPRITE_SIZE)
            + getSpriteDimensions().height();
        return of(worldX, topEdgeWorldY, Z_DEPTH_ITEM_REWARD);
    }

    /**
     * Maps a sprite-pixel position to the quad's world translation, which jME takes as the quad's
     * <b>bottom-left</b> corner.
     *
     * <p>That anchoring is why this is height-agnostic: the bottom edge is the enemy's feet line at
     * {@code Y + BODY_SIZE_PIXELS} whatever the quad's height, so a taller sprite simply grows upward
     * from the same point.
     *
     * @param position the enemy's current sprite-pixel position
     * @return the world offset to translate the sprite to, at the enemy's own base depth, or {@code null}
     *         if it has no geometry yet
     */
    default WorldOffset pixelToWorldOffset(final PixelPosition position) {
        if (getSpriteGeometry() == null) {
            return null;
        }
        final int rows = getGameEngine().getLevelScene().getDimensions().rows();
        final float worldX = (float) (position.x() / TILE_SPRITE_SIZE);
        // Drop the sprite by one logical pixel, for the same reason SuperMushroom does: resting feet
        // are mathematically flush with the tile top but rasterise a pixel high, leaving a seam above
        // the surface. Purely visual - the collision maths above is untouched.
        final double drawY = position.y() + slopeDrawOffsetPixels(position);
        final float worldY = (rows - 1) - (float) (drawY / TILE_SPRITE_SIZE) - 1f / TILE_SPRITE_SIZE;
        return WorldOffset.of(
            worldX,
            worldY,
            getBaseDepth()
        );
    }

    /**
     * @param proposed the position the object is about to move to
     * @return {@code true} if its leading edge (right when travelling right, left otherwise) would enter a solid tile
     *         there. A ramp, the ground a ramp leads up onto, and a ceiling ramp are not walls.
     */
    default boolean isWallAhead(final PixelPosition proposed) {
        final int midRow = getPosition().plusY(BODY_SIZE_PIXELS / 2.0).row();
        final boolean movingRight = getVelocity().movingRight();
        final int leadingColumn = movingRight
            ? proposed.plusX(BODY_SIZE_PIXELS - 1).column()
            : proposed.column();
        final Coordinates cell = Coordinates.of(leadingColumn, midRow);
        return getCollisionGrid().isWallOrCeilingSolidTile(cell)
            && !getCollisionGrid().isCeilingRampAt(cell)
            && !getCollisionGrid().isClimbableFromTheSide(cell, movingRight);
    }

    /**
     * @param proposed the position the object is about to move to
     * @return {@code true} if a flat solid tile sits under its feet there and it is shallow enough into that tile to be
     *         landing on it. Ramps are left to {@link #findLandingY(PixelPosition)}.
     */
    default boolean isGroundBelow(final PixelPosition proposed) {
        final double depthIntoTile = proposed.y() - (double) proposed.row() * TILE_SPRITE_SIZE;
        if (depthIntoTile >= FLOOR_DETECTION_DEPTH_LIMIT_PIXELS) {
            return false;
        }
        final int centerColumn = getPosition().plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int feetRow = proposed.plusY(BODY_SIZE_PIXELS).row();
        final Coordinates cell = Coordinates.of(centerColumn, feetRow);
        return getCollisionGrid().isGroundSolidTile(cell) && !getCollisionGrid().isRampAt(cell);
    }

    /**
     * Where a descending object comes to rest when it moves to {@code proposed}: on the surface of a ramp under its
     * center, which it also climbs onto, or on top of a flat tile it is landing on. Landing also records how far the
     * object follows that ramp if it is not on the ground next time ({@link #followSlope(PixelPosition)}).
     *
     * @param proposed the position the object is about to move to
     * @return the Y to rest at, or empty when there is no ground to land on
     */
    default OptionalDouble findLandingY(final PixelPosition proposed) {
        final OptionalDouble restingY = restingYAt(proposed);
        if (restingY.isPresent()) {
            setSlopeFollowPixels(slopeFollowPixelsOn(restingY.getAsDouble()));
        }
        return restingY;
    }

    /**
     * Moves a descending object that would not land at {@code proposed} by the slope it last landed on, once: down a
     * ramp it was walking down, up one it was walking up. See kb/slopes.md, "Enemies and power-ups on a slope".
     *
     * @param proposed the position the object is about to move to
     * @return where it moves to instead
     */
    default PixelPosition followSlope(final PixelPosition proposed) {
        final int pixels = getSlopeFollowPixels();
        if (pixels == 0 || !getVelocity().descending() || restingYAt(proposed).isPresent()) {
            return proposed;
        }
        setSlopeFollowPixels(0);
        return proposed.plusY(pixels);
    }

    /** Objects that walk on ramps keep this in a field; one that never follows a ramp down. */
    default int getSlopeFollowPixels() {
        return 0;
    }

    default void setSlopeFollowPixels(final int pixels) {
    }

    private OptionalDouble restingYAt(final PixelPosition proposed) {
        final int centreX = (int) floor(getPosition().x() + BODY_SIZE_PIXELS / 2.0);
        final double feetY = proposed.y() + BODY_SIZE_PIXELS;
        final OptionalInt rampSurfaceY = getCollisionGrid().findRampSurfaceNear(centreX, feetY);
        if (rampSurfaceY.isPresent()) {
            return OptionalDouble.of(rampSurfaceY.getAsInt() - BODY_SIZE_PIXELS);
        }
        if (isGroundBelow(proposed)) {
            final int feetRow = proposed.plusY(BODY_SIZE_PIXELS).row();
            return OptionalDouble.of((double) feetRow * TILE_SPRITE_SIZE - BODY_SIZE_PIXELS);
        }
        return OptionalDouble.empty();
    }

    private int slopeFollowPixelsOn(final double restingY) {
        final int centreX = (int) floor(getPosition().x() + BODY_SIZE_PIXELS / 2.0);
        final int surfaceY = (int) floor(restingY) + BODY_SIZE_PIXELS;
        final Coordinates cell = Coordinates.of(
            floorDiv(centreX, TILE_SPRITE_SIZE),
            floorDiv(surfaceY, TILE_SPRITE_SIZE)
        );
        // A rightward speed under a whole pixel still counts as 1; a leftward one rounds down, so it is never 0.
        final int velocityX = getVelocity().x();
        final int wholePixels = velocityX >= 0 ? max(1, getVelocity().wholePixelsX()) : getVelocity().wholePixelsX();
        return getCollisionGrid()
            .findSlopeAt(cell)
            .map(slope -> slope.risesToTheRight() ? -wholePixels : wholePixels)
            .orElse(0);
    }
}
