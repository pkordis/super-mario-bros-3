package house.x1337.app.smb3.game.collision;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.WaterProbe;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.level.area.MovingAreaRuntime;
import house.x1337.app.smb3.game.object.level.BakedLayerPainter;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.block.motion.BlockMotionManager;
import house.x1337.app.smb3.game.object.level.lava.LavaLevelObject;
import house.x1337.app.smb3.game.object.level.platform.MovingSolidLevelObject;
import house.x1337.app.smb3.game.object.level.platform.MovingSolidMotionManager;
import house.x1337.app.smb3.game.object.level.water.WaterLevelObject;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.event.PowerSwitchExpiredEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.collision.CollisionProbe;
import house.x1337.app.smb3.model.game.collision.DirectionalProbes;
import house.x1337.app.smb3.model.game.collision.ProbeLocation;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.util.GameMath;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;
import java.util.OptionalInt;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.GameConstants.GRAVITY_SLOW;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.UP;
import static house.x1337.app.smb3.model.game.Coordinates.fromPlayerOffset;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.collision.CollisionOffsets.LARGE_PROBES;
import static house.x1337.app.smb3.model.game.collision.CollisionOffsets.LARGE_SLOPED_PROBES;
import static house.x1337.app.smb3.model.game.collision.CollisionOffsets.SMALL_PROBES;
import static house.x1337.app.smb3.model.game.collision.CollisionOffsets.SMALL_SLOPED_PROBES;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;
import static java.lang.Math.floorMod;

/**
 * Resolves the players against the scene's static terrain, and answers the terrain queries of everything else that
 * moves through it. How ramps are walked, and the limits below, are in {@code kb/slopes.md}.
 *
 * <p>On a ramp the player is stood on the surface under {@link #SLOPE_FEET_PROBE}: pulled up out of the ground by at
 * most {@value #SLOPE_CLIMB_LIMIT_PIXELS} pixels (a flat surface only by less than {@value #FLAT_SNAP_LIMIT_PIXELS}),
 * and, while grounded, pulled down onto ground at most {@value #SLOPE_STICK_PIXELS} pixels below. A player rising no
 * faster than {@value #SLOPE_LANDING_MIN_Y_VELOCITY} px/frame can already land on one.
 *
 * <p>In the air, a head inside a ceiling ramp, probed at {@link #CEILING_RAMP_HEAD_PROBE} (or
 * {@link #SMALL_CEILING_RAMP_HEAD_PROBE} small or ducking), pushes the player down. See {@code kb/slopes.md}, "Ceiling
 * ramps".
 */
@Data
@Slf4j
@Prototype
@RequiredArgsConstructor
public final class StaticEnvironmentCollisionGrid implements GameEngineAware, GameMath {
    static final double SLOPE_LANDING_MIN_Y_VELOCITY = -1.75;
    static final int FLAT_SNAP_LIMIT_PIXELS = 6;
    static final int LEFT_FOOT_X = 4;
    static final int RIGHT_FOOT_X = 11;
    static final int SLOPE_CLIMB_LIMIT_PIXELS = 10;
    static final int SLOPE_STICK_PIXELS = 6;
    static final int WALKER_SLOPE_CLIMB_LIMIT_PIXELS = 8;
    static final Coordinates SLOPE_FEET_PROBE = of(8, 32);
    static final Coordinates FEET_CENTRE_PROBE = of(8, 32);
    static final Coordinates CEILING_RAMP_HEAD_PROBE = of(8, 5);
    static final Coordinates SMALL_CEILING_RAMP_HEAD_PROBE = of(8, 18);

    private final GameEngine gameEngine;
    private final PowerSwitchTimeWindow powerSwitchTimeWindow;

    private LevelObject[][] objects;
    private LevelObject[][] underlayObjects;
    private LevelSceneLayerType[][] surfaceLayers;
    private LevelSceneLayerType[][] underlayLayers;
    private LevelSceneDimensions dimensions;
    /** The scene's moving area, whose cells this grid no longer holds; {@code null} when the scene has none. */
    private MovingAreaRuntime movingAreaRuntime;
    private int firstPlayerColumn;
    private int lastPlayerColumn = Integer.MAX_VALUE;

    /**
     * The Y of the probe point that last hit a block, in level pixels: the head probe for a hit from below, an in-front
     * probe for the player running into a side, and the tail's or a kicked shell's probe for a strike from the side. A
     * coin out of the block launches from this height.
     */
    private int bumpProbeY;

    /**
     * Kills the players touching lava, collects whatever the players overlap while the P-Switch window is open, then
     * counts the window down, in that order so the window's last tick can still be collected.
     */
    public void tick() {
        for (final Player player : gameEngine.getAllPlayers()) {
            if (player instanceof final LevelScenePlayer levelScenePlayer) {
                resolveLavaContact(levelScenePlayer, levelScenePlayer.getObjectCollisionBounds());
                if (powerSwitchTimeWindow.isActive()) {
                    resolvePlayerOverlaps(levelScenePlayer, levelScenePlayer.getObjectCollisionBounds());
                }
            }
        }
        countDownPowerSwitchTimeWindow();
    }

    /**
     * Counts the P-Switch window down by one tick and publishes {@link PowerSwitchExpiredEvent} on the tick it runs
     * out. Besides {@link #tick()}, the engine calls it on the ticks a player halts gameplay, as the window keeps
     * counting while the player goes through a pipe or grows.
     */
    public void countDownPowerSwitchTimeWindow() {
        if (powerSwitchTimeWindow.tick()) {
            gameEngine.publish(new PowerSwitchExpiredEvent());
        }
    }

    /**
     * Handles Player's collision against solid tiles (wall and ground).
     * Returns {@code true} if a horizontal wall hit occurred this frame.
     */
    public boolean handleCollision(
        final LevelScenePlayer levelScenePlayer,
        final boolean lowClearance
    ) {
        final PlayerPosition position = levelScenePlayer.getPosition();
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        // The ceiling flag is cleared before anything else
        runtimeState.setHitCeiling(false);
        runtimeState.setSlopePull(0);
        resolveCeilingRamp(levelScenePlayer);
        final boolean playerIsMovingUp = position.getDY() < 0;
        final boolean playerIsLeftHalf = tileModulo(position.getX()) < 8;
        final boolean nearRamp = isNearRamp(levelScenePlayer);

        final CollisionProbe probe = resolveProbe(
            levelScenePlayer,
            playerIsMovingUp,
            playerIsLeftHalf,
            nearRamp
        );
        final ProbeLocation tVert = probe.vertical();
        final ProbeLocation tHoriz = probe.horizontal();

        final boolean solidVert = isSolidVert(levelScenePlayer, tVert, playerIsMovingUp, nearRamp)
            || isHeadInHiddenObject(levelScenePlayer, tVert, playerIsMovingUp);

        final boolean solidHoriz1 = isWallInFront(levelScenePlayer, tHoriz.first(), playerIsLeftHalf);
        final boolean solidHoriz2 = isWallInFront(levelScenePlayer, tHoriz.second(), playerIsLeftHalf);
        final boolean oneWayHoriz1 = isOneWayTileFromPlayer(levelScenePlayer, tHoriz.first());
        final boolean oneWayHoriz2 = isOneWayTileFromPlayer(levelScenePlayer, tHoriz.second());
        final boolean solidHoriz = (solidHoriz1 && !oneWayHoriz1) || (solidHoriz2 && !oneWayHoriz2);

        // A wall in front nudges the player out by 1 px a tick, whatever its velocity, which is what lets a jump
        // slide off a corner. See kb/code-notes/StaticEnvironmentCollisionGrid.md, "Horizontal collision".
        boolean hitWall = false;
        final int leftEdgeOffset = levelScenePlayer.isLarge() ? 2 : 3;
        final int rightEdgeOffset = levelScenePlayer.isLarge() ? 14 : 13;
        if (solidHoriz && !lowClearance) {
            // Touching a wall keeps the walk animation cycling: the walk
            // animation advances on any wall touch, before the alignment and
            // velocity checks.
            hitWall = true;

            final int dir = playerIsLeftHalf ? -1 : 1;
            final int edx = playerIsLeftHalf ? rightEdgeOffset : leftEdgeOffset;
            final double edgeX = position.getX() + edx;
            final double localX = tileModulo(edgeX);

            // Halted on every tick a wall is detected, nudged or not, or the player drifts in and out of it.
            final boolean movingIntoWall = (dir == 1 && position.getDX() < 0)
                || (dir == -1 && position.getDX() > 0);
            if (movingIntoWall) {
                position.setDX(0);
            }

            // Nudged only until the facing edge is on the tile boundary, so a flush player rests against the wall.
            if (floor(localX) != 0) {
                position.addToX(dir);
            }

            strikeTheWallFromTheSide(
                levelScenePlayer,
                tHoriz,
                solidHoriz1 && !oneWayHoriz1,
                solidHoriz2 && !oneWayHoriz2
            );
        }

        // The moving area's sides hold the player back like walls
        if (movingAreaRuntime != null && movingAreaRuntime.holdBackAtTheSides(levelScenePlayer)) {
            hitWall = true;
        }

        // Vertical collision
        final boolean slopeLandingAllowed = position.getDY() >= SLOPE_LANDING_MIN_Y_VELOCITY || !runtimeState.isInAir();
        if (nearRamp && slopeLandingAllowed && resolveSlopedGround(levelScenePlayer)) {
            return hitWall;
        }
        if (position.getDY() >= 0 || !runtimeState.isInAir()) {
            if (solidVert) {
                final double localY = tileModulo(floor(position.getY()));
                if (localY < 6) {
                    if (localY == 1) {
                        position.decrementY();
                    } else if (localY != 0) {
                        position.subtractFromY(2);
                    }
                    runtimeState.stop();
                    position.setDY(0);
                }
                handleStandingOnObjects(levelScenePlayer, tVert);
            } else if (standsOnAMovingSolid(levelScenePlayer)) {
                runtimeState.stop();
                position.setDY(0);
            } else if (movingAreaRuntime != null && movingAreaRuntime.standOnTop(levelScenePlayer)) {
                // Stood on the moving area, which carries the player once it has moved
                return hitWall;
            } else if (!runtimeState.isInAir()) {
                // Walked off ledge
                position.setDY(0);
                runtimeState.fall();
            }
        } else {
            // Moving up
            if (solidVert) {
                // Head hitting objects. The ceiling flag is what lets the player into an upside-down pipe
                // (rising, airborne, head tile solid).
                runtimeState.setHitCeiling(true);
                position.setDY(GRAVITY_SLOW / TILE_SPRITE_SIZE);
                handleVerticalCollision(levelScenePlayer, tVert);
            } else if (movingAreaRuntime != null) {
                movingAreaRuntime.strikeTheHead(levelScenePlayer);
            }
        }
        return hitWall;
    }

    /**
     * Stands the player on the top of a moving solid their feet come down on or rest on this tick, such as a wooden
     * platform, which then carries them once it has moved.
     */
    private boolean standsOnAMovingSolid(final LevelScenePlayer levelScenePlayer) {
        if (gameEngine == null) {
            return false;
        }
        for (final MovingSolidMotionManager<?> manager : getMotionManagers(MovingSolidMotionManager.class)) {
            for (final MovingSolidLevelObject solid : manager.getMovingSolids()) {
                if (solid.supportsFeetOf(levelScenePlayer)) {
                    solid.standOnTop(levelScenePlayer);
                    solid.carry(levelScenePlayer);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Dispatches {@link LevelObject#onCollisionFromTheSide} to the wall the in-front probes found, upper probe first:
     * a tile that reacts takes this tick's side strike, and the lower probe's tile is left alone.
     */
    private void strikeTheWallFromTheSide(
        final LevelScenePlayer levelScenePlayer,
        final ProbeLocation tileHorizontal,
        final boolean lowerIsWall,
        final boolean upperIsWall
    ) {
        if (upperIsWall && strikeFromTheSide(levelScenePlayer, tileHorizontal.second())) {
            return;
        }
        if (lowerIsWall) {
            strikeFromTheSide(levelScenePlayer, tileHorizontal.first());
        }
    }

    private boolean strikeFromTheSide(
        final LevelScenePlayer levelScenePlayer,
        final Coordinates probe
    ) {
        final Coordinates cell = fromPlayerOffset(levelScenePlayer, probe);
        if (isOutsideTheGrid(cell)) {
            return false;
        }
        // A coin out of the struck block launches from the probe's height
        bumpProbeY = (int) floor(levelScenePlayer.getPosition().getY()) + probe.y();
        return getLevelObjectAt(cell).onCollisionFromTheSide(levelScenePlayer);
    }

    private void handleVerticalCollision(
        final LevelScenePlayer levelScenePlayer,
        final ProbeLocation tileVertical
    ) {
        final Coordinates cell = fromPlayerOffset(levelScenePlayer, tileVertical.first());
        if (isOutsideTheGrid(cell)) {
            return;
        }
        final LevelObject hitObject = getLevelObjectAt(cell);
        if (levelScenePlayer.getOrientation().getVertical() == UP) {
            bumpProbeY = (int) floor(levelScenePlayer.getPosition().getY()) + tileVertical.first().y();
            hitObject.onCollisionFromBelow(levelScenePlayer);
        }
    }

    /** Dispatches {@link LevelObject#onCollisionFromAbove} to the cell under each foot, once if they share it. */
    private void handleStandingOnObjects(
        final LevelScenePlayer levelScenePlayer,
        final ProbeLocation tVert
    ) {
        final Coordinates leftFoot = fromPlayerOffset(levelScenePlayer, tVert.first());
        final Coordinates rightFoot = fromPlayerOffset(levelScenePlayer, tVert.second());
        dispatchStandingOn(levelScenePlayer, leftFoot);
        if (!rightFoot.equals(leftFoot)) {
            dispatchStandingOn(levelScenePlayer, rightFoot);
        }
    }

    private void dispatchStandingOn(
        final LevelScenePlayer levelScenePlayer,
        final Coordinates cell
    ) {
        if (isOutsideTheGrid(cell)) {
            return;
        }
        getLevelObjectAt(cell).onCollisionFromAbove(levelScenePlayer);
    }

    /** Dispatches {@link LevelObject#onTailAttack} to the single tile containing the tail's probe point. */
    public void resolveTailAttack(
        final LevelScenePlayer levelScenePlayer,
        final double probeX,
        final double probeY
    ) {
        findProbedObject(probeX, probeY).ifPresent(object -> object.onTailAttack(levelScenePlayer));
    }

    /**
     * Dispatches {@link LevelObject#onKickedObjectStrike} to the single tile containing a kicked object's probe point,
     * the same lookup {@link #resolveTailAttack} makes.
     *
     * @param closestPlayer the player closest to the kicked object
     */
    public void resolveKickedObjectStrike(
        final LevelScenePlayer closestPlayer,
        final double probeX,
        final double probeY
    ) {
        findProbedObject(probeX, probeY).ifPresent(object -> object.onKickedObjectStrike(closestPlayer));
    }

    private Optional<LevelObject> findProbedObject(
        final double probeX,
        final double probeY
    ) {
        final Coordinates probedCell = of(
            (int) floor(probeX / TILE_SPRITE_SIZE),
            (int) floor(probeY / TILE_SPRITE_SIZE)
        );
        final LevelObject object = getLevelObjectAt(probedCell);
        if (object == EMPTY_LEVEL_OBJECT) {
            return Optional.empty();
        }
        // A coin out of the struck block launches from the probe's height
        bumpProbeY = (int) floor(probeY);
        return Optional.of(object);
    }


    /** Dispatches {@link LevelObject#onPlayerOverlap} to every tile the player's box overlaps, solid or not. */
    public void resolvePlayerOverlaps(
        final LevelScenePlayer levelScenePlayer,
        final AxisAlignedBoundingBox bounds
    ) {
        // Half-open edges: the right/bottom edge belongs to the next cell, so step back one pixel.
        final int firstColumn = (int) floor(bounds.left() / TILE_SPRITE_SIZE);
        final int lastColumn = (int) floor((bounds.right() - 1) / TILE_SPRITE_SIZE);
        final int firstRow = (int) floor(bounds.top() / TILE_SPRITE_SIZE);
        final int lastRow = (int) floor((bounds.bottom() - 1) / TILE_SPRITE_SIZE);

        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                final LevelObject object = getLevelObjectAt(of(column, row));
                if (object != EMPTY_LEVEL_OBJECT) {
                    object.onPlayerOverlap(levelScenePlayer);
                }
            }
        }
    }

    /** Lets every lava tile the player's box overlaps, surface or not, kill the player. */
    public void resolveLavaContact(
        final LevelScenePlayer levelScenePlayer,
        final AxisAlignedBoundingBox bounds
    ) {
        final int firstColumn = (int) floor(bounds.left() / TILE_SPRITE_SIZE);
        final int lastColumn = (int) floor((bounds.right() - 1) / TILE_SPRITE_SIZE);
        final int firstRow = (int) floor(bounds.top() / TILE_SPRITE_SIZE);
        final int lastRow = (int) floor((bounds.bottom() - 1) / TILE_SPRITE_SIZE);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (getLevelObjectAt(of(column, row)) instanceof final LavaLevelObject lava) {
                    lava.onPlayerOverlap(levelScenePlayer);
                }
            }
        }
    }

    public LevelObject getLevelObjectAt(final Coordinates offset) {
        try {
            return objects[offset.y()][offset.x()];
        }  catch (final ArrayIndexOutOfBoundsException e) {
            return EMPTY_LEVEL_OBJECT;
        }
    }

    /**
     * Retires the object at {@code offset}, exposing the tile beneath it. The underlay slot is emptied as it is
     * promoted, so retiring the cell twice clears it.
     */
    public void removeLevelObjectAt(final Coordinates offset) {
        try {
            objects[offset.y()][offset.x()] = underlayObjects[offset.y()][offset.x()];
            underlayObjects[offset.y()][offset.x()] = EMPTY_LEVEL_OBJECT;
            if (surfaceLayers != null && underlayLayers != null) {
                surfaceLayers[offset.y()][offset.x()] = underlayLayers[offset.y()][offset.x()];
                underlayLayers[offset.y()][offset.x()] = null;
            }
        } catch (final ArrayIndexOutOfBoundsException e) {
            log.error("removeLevelObjectAt error", e);
        }
    }

    /**
     * Which layer paints the tile currently showing at {@code offset} — the layer whose baked texture has
     * to be erased when that tile is retired.
     *
     * @param offset the cell to look up
     * @return that cell's layer, falling back to {@code INTERACTIVE_OBJECTS} when unknown, since a
     *         tile-bound interactive object is what a caller retiring a cell is almost always holding
     */
    public LevelSceneLayerType getSourceLayerAt(final Coordinates offset) {
        if (surfaceLayers == null) {
            return INTERACTIVE_OBJECTS;
        }
        try {
            final LevelSceneLayerType sourceLayer = surfaceLayers[offset.y()][offset.x()];
            return sourceLayer == null ? INTERACTIVE_OBJECTS : sourceLayer;
        } catch (final ArrayIndexOutOfBoundsException e) {
            return INTERACTIVE_OBJECTS;
        }
    }

    public void placeLevelObjectAt(final Coordinates offset, final LevelObject levelObject) {
        try {
            objects[offset.y()][offset.x()] = levelObject;
        } catch (final ArrayIndexOutOfBoundsException e) {
            log.error("placeLevelObjectAt error", e);
        }
    }

    /**
     * Near a ramp, the feet leave the ramp itself to {@link #resolveSlopedGround(LevelScenePlayer)}: only flat ground
     * under a foot counts here. A rising head leaves ceiling ramps to {@link #resolveCeilingRamp(LevelScenePlayer)}.
     */
    private boolean isSolidVert(
        final Player player,
        final ProbeLocation tVert,
        final boolean playerIsMovingUp,
        final boolean nearRamp
    ) {
        final boolean feetIgnoreRamps = nearRamp && !playerIsMovingUp;
        final boolean solidVert1 = feetIgnoreRamps
            ? collidesIgnoringRampsAtOffset(player, tVert.first())
            : collidesAtOffset(player, tVert.first(), playerIsMovingUp);
        final boolean solidVert2 = feetIgnoreRamps
            ? collidesIgnoringRampsAtOffset(player, tVert.second())
            : collidesAtOffset(player, tVert.second(), playerIsMovingUp);
        final boolean solidVert;
        if (playerIsMovingUp) {
            final boolean oneWayVert1 = isOneWayTileFromPlayer(player, tVert.first());
            final boolean oneWayVert2 = isOneWayTileFromPlayer(player, tVert.second());
            solidVert = (solidVert1 && !oneWayVert1) || (solidVert2 && !oneWayVert2);
        } else {
            solidVert = solidVert1 || solidVert2;
        }
        return solidVert;
    }

    /**
     * A rising, airborne player whose head probe is inside a hidden object strikes it like a ceiling. The object is
     * not solid, so this is the only way its head hit is reached.
     */
    private boolean isHeadInHiddenObject(
        final LevelScenePlayer levelScenePlayer,
        final ProbeLocation tVert,
        final boolean playerIsMovingUp
    ) {
        if (!playerIsMovingUp || !levelScenePlayer.getRuntimeState().isInAir()) {
            return false;
        }
        final Coordinates cell = fromPlayerOffset(levelScenePlayer, tVert.first());
        return !isOutsideTheGrid(cell) && getLevelObjectAt(cell).isHidden();
    }

    /** Clears the cell of every hidden object, and of every one the game never shows, from the layer it is on. */
    public void eraseHiddenObjects() {
        for (int row = 0; row < objects.length; row++) {
            for (int column = 0; column < objects[row].length; column++) {
                final Coordinates cell = of(column, row);
                final LevelObject object = objects[row][column];
                final boolean unseen = object.isHidden() || !object.isShownInTheGame();
                if (unseen && object instanceof final BakedLayerPainter painter) {
                    painter.eraseFromBakedTexture(
                        gameEngine.getLayerGeometry(getSourceLayerAt(cell)),
                        dimensions,
                        cell
                    );
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Probe resolution
    // -------------------------------------------------------------------------

    private CollisionProbe resolveProbe(
        final LevelScenePlayer levelScenePlayer,
        final boolean movingUp,
        final boolean leftHalf,
        final boolean nearRamp
    ) {
        final boolean small = !levelScenePlayer.isLarge() || levelScenePlayer.getRuntimeState().isDucking();
        final DirectionalProbes probes = nearRamp
            ? (small ? SMALL_SLOPED_PROBES : LARGE_SLOPED_PROBES)
            : (small ? SMALL_PROBES : LARGE_PROBES);
        return probes.resolve(movingUp, leftHalf);
    }

    // -------------------------------------------------------------------------
    // Ramps
    // -------------------------------------------------------------------------

    /**
     * Pushes an airborne player whose head is inside a ceiling ramp down by as far as it is in, and stops a rise. The
     * head is then on the underside's lowest solid pixel, which pushes no further.
     */
    private void resolveCeilingRamp(final LevelScenePlayer levelScenePlayer) {
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        if (!runtimeState.isInAir()) {
            return;
        }
        final boolean small = !levelScenePlayer.isLarge() || runtimeState.isDucking();
        final Coordinates probe = small ? SMALL_CEILING_RAMP_HEAD_PROBE : CEILING_RAMP_HEAD_PROBE;
        final PlayerPosition position = levelScenePlayer.getPosition();
        final int headX = (int) floor(position.getX()) + probe.x();
        final int headY = (int) floor(position.getY()) + probe.y();
        final Coordinates cell = of(floorDiv(headX, TILE_SPRITE_SIZE), floorDiv(headY, TILE_SPRITE_SIZE));
        findCeilingSlopeAt(cell)
            .filter(slope -> slope.isCeilingSolidAt(headX, headY))
            .ifPresent(slope -> {
                runtimeState.setHitCeiling(true);
                if (position.getDY() < 0) {
                    position.setDY(0);
                }
                position.setY(position.getY() + slope.surfaceDepthAt(headX) - floorMod(headY, TILE_SPRITE_SIZE));
            });
    }

    public boolean isCeilingRampAt(final Coordinates cell) {
        return findCeilingSlopeAt(cell).isPresent();
    }

    public Optional<RampProfile> findCeilingSlopeAt(final Coordinates cell) {
        return getLevelObjectAt(cell).findCeilingSlopeProfile();
    }

    /**
     * Whether a ramp lies under the player's feet, or close enough above or below them to be stepped onto this frame.
     */
    private boolean isNearRamp(final LevelScenePlayer levelScenePlayer) {
        final PlayerPosition position = levelScenePlayer.getPosition();
        final int x = (int) floor(position.getX());
        final int feetY = (int) floor(position.getY()) + SLOPE_FEET_PROBE.y();
        final int lastColumn = floorDiv(x + RIGHT_FOOT_X, TILE_SPRITE_SIZE);
        final int lastRow = floorDiv(feetY + SLOPE_STICK_PIXELS, TILE_SPRITE_SIZE);
        for (int column = floorDiv(x + LEFT_FOOT_X, TILE_SPRITE_SIZE); column <= lastColumn; column++) {
            for (int row = floorDiv(feetY - SLOPE_CLIMB_LIMIT_PIXELS, TILE_SPRITE_SIZE); row <= lastRow; row++) {
                if (isRampAt(of(column, row))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Stands the player on the ground under the centre of their feet, pixel by pixel, climbing onto a ramp's surface
     * or following it down. See {@code kb/slopes.md}, "Player on a slope".
     *
     * @return {@code false} when the ground under the centre is not something this can resolve (too deep to climb
     *         out of, or no ground at all while airborne), leaving it to the tile-based resolution
     */
    private boolean resolveSlopedGround(final LevelScenePlayer levelScenePlayer) {
        final PlayerPosition position = levelScenePlayer.getPosition();
        final int centreX = (int) floor(position.getX()) + SLOPE_FEET_PROBE.x();
        final int feetY = (int) floor(position.getY()) + SLOPE_FEET_PROBE.y();
        if (isSolidPixelForPlayer(levelScenePlayer, centreX, feetY)) {
            int surfaceY = feetY;
            while (isSolidPixelForPlayer(levelScenePlayer, centreX, surfaceY - 1)) {
                surfaceY--;
                if (feetY - surfaceY > SLOPE_CLIMB_LIMIT_PIXELS) {
                    return false;
                }
            }
            if (!isRampPixel(centreX, surfaceY) && feetY - surfaceY >= FLAT_SNAP_LIMIT_PIXELS) {
                return false;
            }
            standOnSlopedGround(levelScenePlayer, centreX, surfaceY);
            return true;
        }
        if (levelScenePlayer.getRuntimeState().isInAir()) {
            return false;
        }
        for (int surfaceY = feetY + 1; surfaceY <= feetY + SLOPE_STICK_PIXELS; surfaceY++) {
            if (isSolidPixelForPlayer(levelScenePlayer, centreX, surfaceY)) {
                standOnSlopedGround(levelScenePlayer, centreX, surfaceY);
                return true;
            }
        }
        return false;
    }

    private void standOnSlopedGround(
        final LevelScenePlayer levelScenePlayer,
        final int centreX,
        final int surfaceY
    ) {
        final PlayerPosition position = levelScenePlayer.getPosition();
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        position.setY(surfaceY - SLOPE_FEET_PROBE.y());
        position.setDY(0);
        runtimeState.stop();
        final Coordinates groundCell = of(floorDiv(centreX, TILE_SPRITE_SIZE), floorDiv(surfaceY, TILE_SPRITE_SIZE));
        runtimeState.setSlopePull(findSlopeAt(groundCell).map(RampProfile::playerPull).orElse(0));
        dispatchStandingOn(levelScenePlayer, groundCell);
    }

    private boolean isRampPixel(
        final int x,
        final int y
    ) {
        return isRampAt(of(floorDiv(x, TILE_SPRITE_SIZE), floorDiv(y, TILE_SPRITE_SIZE)));
    }

    public boolean isRampAt(final Coordinates cell) {
        return findSlopeAt(cell).isPresent();
    }

    public Optional<RampProfile> findSlopeAt(final Coordinates cell) {
        return getLevelObjectAt(cell).findSlopeProfile();
    }

    /**
     * Finds the sloped ground a ground walker stands on: a ramp's surface, or the top of flat ground a ramp runs onto,
     * under pixel column {@code x} in the walker's feet row or the rows either side. It is found when the feet have
     * reached it, up to {@value #WALKER_SLOPE_CLIMB_LIMIT_PIXELS} pixels below it (climbing).
     *
     * @return the surface's Y in level pixels, or empty when no sloped ground is that close
     */
    public OptionalInt findRampSurfaceNear(
        final int x,
        final double feetY
    ) {
        final int column = floorDiv(x, TILE_SPRITE_SIZE);
        final int feetRow = floorDiv((int) floor(feetY), TILE_SPRITE_SIZE);
        for (int row = feetRow - 1; row <= feetRow + 1; row++) {
            final OptionalInt surfaceY = slopedSurfaceAt(of(column, row), x);
            if (surfaceY.isEmpty()) {
                continue;
            }
            final int y = surfaceY.getAsInt();
            if (feetY >= y && feetY <= y + WALKER_SLOPE_CLIMB_LIMIT_PIXELS) {
                return surfaceY;
            }
        }
        return OptionalInt.empty();
    }

    /**
     * How far below its position to draw an object standing on a ramp, so that it glides along the straight ramp
     * behind the tile's pixels ({@link RampProfile#idealSurfaceDepthAt(double)}) instead of stepping a whole pixel at
     * a time. Drawing only, collision keeps the whole-pixel surface.
     *
     * @param centreX the object's centre, in level pixels with the fraction
     * @param feetY   the Y of its feet, in level pixels
     * @return the offset in pixels, or 0 when the feet are not on a ramp's surface
     */
    public double findSlopeDrawOffset(
        final double centreX,
        final double feetY
    ) {
        final int x = (int) floor(centreX);
        final Coordinates cell = of(floorDiv(x, TILE_SPRITE_SIZE), floorDiv((int) floor(feetY), TILE_SPRITE_SIZE));
        final double tileTop = cell.y() * (double) TILE_SPRITE_SIZE;
        return findSlopeAt(cell)
            .filter(slope -> tileTop + slope.surfaceDepthAt(x) == feetY)
            .map(slope -> tileTop + slope.idealSurfaceDepthAt(centreX - cell.x() * (double) TILE_SPRITE_SIZE) - feetY)
            .orElse(0.0);
    }

    /**
     * The player's {@link #findSlopeDrawOffset(double, double)}, measured under the centre of their feet, or 0 while
     * they are in the air.
     */
    public double findSlopeDrawOffset(final LevelScenePlayer levelScenePlayer) {
        if (levelScenePlayer.getRuntimeState().isInAir()) {
            return 0;
        }
        final PlayerPosition position = levelScenePlayer.getPosition();
        return findSlopeDrawOffset(
            position.getX() + SLOPE_FEET_PROBE.x(),
            floor(position.getY()) + SLOPE_FEET_PROBE.y()
        );
    }

    private OptionalInt slopedSurfaceAt(
        final Coordinates cell,
        final int x
    ) {
        final Optional<RampProfile> slope = findSlopeAt(cell);
        if (slope.isPresent()) {
            final int depth = slope.get().surfaceDepthAt(x);
            return depth < TILE_SPRITE_SIZE ? OptionalInt.of(cell.y() * TILE_SPRITE_SIZE + depth) : OptionalInt.empty();
        }
        final LevelObject levelObject = getLevelObjectAt(cell);
        final boolean flatGroundBesideARamp = levelObject.isCollidable() && !levelObject.isOneWayPlatform()
            && (isRampAt(of(cell.x() - 1, cell.y())) || isRampAt(of(cell.x() + 1, cell.y()))
            || isRampAt(of(cell.x() - 1, cell.y() - 1)) || isRampAt(of(cell.x() + 1, cell.y() - 1)));
        return flatGroundBesideARamp ? OptionalInt.of(cell.y() * TILE_SPRITE_SIZE) : OptionalInt.empty();
    }

    /**
     * Whether the pixel at {@code (x, y)} in level pixels is solid ground for the player: a ramp only at or below its
     * surface, a ceiling ramp only at or above its underside, a tile not while it lets players through, and the level's
     * sides as {@link #collidesAtOffset(Player, Coordinates)} has them.
     */
    private boolean isSolidPixelForPlayer(
        final Player player,
        final int x,
        final int y
    ) {
        final Coordinates cell = of(floorDiv(x, TILE_SPRITE_SIZE), floorDiv(y, TILE_SPRITE_SIZE));
        if (cell.x() < 0 || cell.x() < firstPlayerColumn || cell.x() > lastPlayerColumn) {
            return true;
        }
        if (cell.x() >= dimensions.columns()) {
            return !(player instanceof final LevelScenePlayer levelScenePlayer && levelScenePlayer.isRunningOff());
        }
        if (cell.y() >= dimensions.rows()) {
            return false;
        }
        final LevelObject levelObject = getLevelObjectAt(cell);
        final Optional<RampProfile> ceilingSlope = levelObject.findCeilingSlopeProfile();
        return ceilingSlope.map(rampProfile -> rampProfile.isCeilingSolidAt(x, y))
            .orElseGet(() -> levelObject
            .findSlopeProfile()
            .map(slope -> slope.isSolidAt(x, y))
            .orElseGet(() -> levelObject.isCollidable() && !levelObject.isPassableForPlayers()));
    }

    /**
     * An in-front probe's test: a tile is a wall unless it can be walked up into from that side (see
     * {@link #isClimbableFromTheSide(Coordinates, boolean)}) or is a ceiling ramp, which is never a wall.
     *
     * @param probingRight whether the probe looks to the player's right
     */
    private boolean isWallInFront(
        final Player player,
        final Coordinates offset,
        final boolean probingRight
    ) {
        final Coordinates cell = fromPlayerOffset(player, offset);
        return collidesAtOffset(player, offset)
            && !isCeilingRampAt(cell)
            && !isClimbableFromTheSide(cell, probingRight);
    }

    /**
     * Whether a walker meeting this solid tile from the side walks up into it instead of against it: a ramp, or ground
     * that a ramp on that side leads up onto. The second is met from the side when a walker climbs fast enough to sink
     * into the slope for a frame. Anything else is a wall, even with a ramp on top of it: a step is reached from the
     * flat, not up a slope.
     *
     * @param approachedFromTheLeft whether the walker comes from the tile's left
     */
    public boolean isClimbableFromTheSide(
        final Coordinates cell,
        final boolean approachedFromTheLeft
    ) {
        if (isRampAt(cell)) {
            return true;
        }
        final int sideColumn = approachedFromTheLeft ? cell.x() - 1 : cell.x() + 1;
        final int edgeFacingTheTile = approachedFromTheLeft ? TILE_SPRITE_SIZE - 1 : 0;
        return findSlopeAt(of(sideColumn, cell.y()))
            .map(slope -> slope.surfaceDepthAt(edgeFacingTheTile) < TILE_SPRITE_SIZE / 2)
            .orElse(false);
    }

    /**
     * Like {@link #collidesAtOffset(Player, Coordinates)}, except that a ramp is not solid at all.
     */
    private boolean collidesIgnoringRampsAtOffset(
        final Player player,
        final Coordinates offset
    ) {
        return !isRampAt(fromPlayerOffset(player, offset)) && collidesAtOffset(player, offset);
    }

    /** {@link #collidesAtOffset(Player, Coordinates)}, except that a ceiling ramp is open to a rising head probe. */
    private boolean collidesAtOffset(
        final Player player,
        final Coordinates offset,
        final boolean headProbe
    ) {
        if (headProbe && isCeilingRampAt(fromPlayerOffset(player, offset))) {
            return false;
        }
        return collidesAtOffset(player, offset);
    }

    /**
     * Whether the tile at a probe offset from the player is solid to the player. The level's sides are solid (open
     * on the right in the run-off), below the level is open. See kb/code-notes/StaticEnvironmentCollisionGrid.md.
     */
    public boolean collidesAtOffset(
        final Player player,
        final Coordinates offset
    ) {
        final PlayerPosition position = player.getPosition();
        return isSolidPixelForPlayer(
            player,
            (int) floor(position.getX()) + offset.x(),
            (int) floor(position.getY()) + offset.y()
        );
    }

    /**
     * Checks whether the object at the given {@link Coordinates} from the player
     * position is a one-way platform.
     */
    public boolean isOneWayTileFromPlayer(
        final Player player,
        final Coordinates offset
    ) {
        final Coordinates cell = fromPlayerOffset(player, offset);

        if (isOutsideTheGrid(cell)) {
            return false;
        }

        return getLevelObjectAt(cell).isOneWayPlatform();
    }

    /**
     * Whether an object falling onto this cell comes to rest on it: solid at the ground, jump-through platforms
     * included. Everything outside the level is open. See kb/code-notes/StaticEnvironmentCollisionGrid.md.
     */
    public boolean isGroundSolidTile(final Coordinates cell) {
        if (isOutsideTheLevel(cell)) {
            return false;
        }
        return getLevelObjectAt(cell).isCollidable();
    }

    /**
     * What the point at level pixels {@code x}, {@code y} is to a swimmer: ground solid enough to stand on
     * (jump-through platforms and ramps included) before water. Everything outside the level is open.
     */
    public WaterProbe probeWater(final double x, final double y) {
        final int column = floorDiv((int) floor(x), TILE_SPRITE_SIZE);
        final Coordinates cell = of(column, floorDiv((int) floor(y), TILE_SPRITE_SIZE));
        if (isGroundSolidTile(cell)) {
            return WaterProbe.SOLID;
        }
        return !isOutsideTheLevel(cell) && getLevelObjectAt(cell) instanceof WaterLevelObject
            ? WaterProbe.WATER
            : WaterProbe.OPEN;
    }

    /**
     * Whether an object rising or walking into this cell is stopped by it: solid at the head and walls, jump-through
     * platforms excluded. Everything outside the level is open.
     */
    public boolean isWallOrCeilingSolidTile(final Coordinates cell) {
        if (isOutsideTheLevel(cell)) {
            return false;
        }
        final LevelObject levelObject = getLevelObjectAt(cell);
        return levelObject.isCollidable() && !levelObject.isOneWayPlatform();
    }

    /**
     * Narrows the level's sides for the players to the given columns, inclusive: the columns beside them are walls to
     * a player, as the cells beside the level are. Enemies and other objects are not affected.
     */
    public void keepPlayersBetween(final int firstColumn, final int lastColumn) {
        firstPlayerColumn = firstColumn;
        lastPlayerColumn = lastColumn;
    }

    /** Whether the cell lies beside, above or below the level. */
    private boolean isOutsideTheLevel(final Coordinates cell) {
        return isOutside(cell, gameEngine.getLevelScene().getDimensions());
    }

    /** Whether the cell lies beside, above or below this grid. */
    private boolean isOutsideTheGrid(final Coordinates cell) {
        return isOutside(cell, dimensions);
    }

    private static boolean isOutside(final Coordinates cell, final LevelSceneDimensions bounds) {
        return cell.x() < 0 || cell.x() >= bounds.columns() || cell.y() < 0 || cell.y() >= bounds.rows();
    }

    /** The live player nearest to a point in level pixels, by squared distance. */
    public Optional<LevelScenePlayer> findClosestPlayerTo(
        final double x,
        final double y
    ) {
        LevelScenePlayer closest = null;
        double closestDistanceSquared = Double.MAX_VALUE;
        for (final Player player : gameEngine.getAllPlayers()) {
            if (player instanceof final LevelScenePlayer levelScenePlayer) {
                final PlayerPosition position = levelScenePlayer.getPosition();
                final double dx = position.getX() - x;
                final double dy = position.getY() - y;
                final double distanceSquared = dx * dx + dy * dy;
                if (distanceSquared < closestDistanceSquared) {
                    closestDistanceSquared = distanceSquared;
                    closest = levelScenePlayer;
                }
            }
        }
        return Optional.ofNullable(closest);
    }

    /**
     * Throws up every player whose feet are on a block bumped from below. Called once all the motion managers have
     * updated, so it sees every bump of this tick whichever manager runs it.
     */
    public void bumpThePlayersOnBumpedBlocks() {
        for (final Player player : gameEngine.getAllPlayers()) {
            if (player instanceof final LevelScenePlayer levelScenePlayer
                && !levelScenePlayer.getRuntimeState().isDying()
                && !levelScenePlayer.getRuntimeState().isInPipe()
                && !levelScenePlayer.getRuntimeState().isWarping()
                && isBlockBumpActiveAt(fromPlayerOffset(levelScenePlayer, FEET_CENTRE_PROBE))) {
                levelScenePlayer.getBumpedFromBelow();
            }
        }
    }

    public boolean isBlockBumpActiveAt(final Coordinates cellOffset) {
        for (final BlockMotionManager blockMotionManager : getMotionManagers(BlockMotionManager.class)) {
            if (blockMotionManager.isBlockBumpActiveAt(cellOffset)) {
                return true;
            }
        }
        return false;
    }
}
