package house.x1337.app.smb3.game.object.level.platform;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.GameRenderer;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PLATFORM;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_CABLE_BOUND;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.FALLING;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.RIDING;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.STILL;
import static house.x1337.app.smb3.game.object.level.platform.CableRideState.WAITING;

/**
 * A wooden platform that rides a cable, its center on the cable's pixels, one pixel a tick. Its stamp is four tiles by
 * two, and the solid plank is the {@value #PLANK_WIDTH_PIXELS} x {@value #PLANK_HEIGHT_PIXELS} px in its middle,
 * {@value #PLANK_INSET_PIXELS} px in from the stamp's left and top.
 *
 * <p>It first goes the way that leads right. On a loop, or between two cogs, it starts at once; it turns back at each
 * cog. On a cable with a free end it waits for a player to stand on it, turns back at a cog, and falls as the free fall
 * platform does once it runs off the free end. See kb/wooden-platform.md, "Cable-bound platforms".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class CableBoundWoodenPlatform implements PlacedPlatform, GameRenderer {
    static final int FALL_ACCELERATION = 1;
    static final int FIXED_POINT_PER_PIXEL = 16;
    static final int PLANK_HEIGHT_PIXELS = TILE_SPRITE_SIZE;
    static final int PLANK_INSET_PIXELS = 8;
    static final int PLANK_WIDTH_PIXELS = 3 * TILE_SPRITE_SIZE;
    static final int STAMP_COLUMNS = 4;
    static final int STAMP_ROWS = 2;
    private static final DimensionsPixels PLANK = new DimensionsPixels(PLANK_WIDTH_PIXELS, PLANK_HEIGHT_PIXELS);
    private static final DimensionsPixels SPRITE = new DimensionsPixels(
        STAMP_COLUMNS * TILE_SPRITE_SIZE,
        STAMP_ROWS * TILE_SPRITE_SIZE
    );
    private static final Dimensions SPRITE_DIMENSIONS = new Dimensions(
        "CableBoundWoodenPlatform",
        STAMP_COLUMNS,
        STAMP_ROWS
    );

    private final LevelObjectType type = WOODEN_PLATFORM_CABLE_BOUND;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final List<LevelScenePlayer> riders = new ArrayList<>();
    private final CableRouteTracer cableRouteTracer = new CableRouteTracer();
    private final GameEngine gameEngine;
    private final Coordinates offset;

    private PixelPosition position;
    private PixelPosition drawnFrom;
    private FixedPointVelocity velocity = FixedPointVelocity.STILL;
    private Tile[][] tiles;
    private Geometry spriteGeometry;
    private boolean spawnedIntoScene;
    private Runnable onRemoval = () -> { };
    private CableNetwork cableNetwork;
    private CableRoute route;
    private CableRideState state;
    private int pointIndex;
    private int direction;

    @PostConstruct
    void init() {
        position = PixelPosition.ofTile(offset).plus(PLANK_INSET_PIXELS, PLANK_INSET_PIXELS);
        drawnFrom = position;
    }

    public void dress(final Tile[][] parts) {
        this.tiles = parts;
    }

    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        boardTheCable();
        drawnFrom = position;
        spriteGeometry = buildSprite();
        gameEngine.getRootNode().attachChild(spriteGeometry);
        placeSprite(1);
    }

    /** Moves the platform one tick, then carries the players standing on it and pushes back the others. */
    @Override
    public void motionUpdate() {
        boardTheCable();
        final boolean stoodOn = !riders.isEmpty();
        final PixelPosition previous = position;
        drawnFrom = position;
        switch (state) {
            case WAITING -> {
                if (stoodOn) {
                    state = RIDING;
                }
            }
            case RIDING -> ride();
            case FALLING -> fall();
            case STILL -> {
                // Nothing to ride.
            }
        }
        moveThePlayers(previous, riders, levelScenePlayers());
        riders.clear();
    }

    @Override
    public void placeSprite(final double alpha) {
        if (spriteGeometry == null) {
            return;
        }
        final PixelPosition drawn = drawnFrom.towards(position, alpha);
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        final double stampLeft = drawn.x() - PLANK_INSET_PIXELS;
        final double stampBottomRowTop = drawn.y() - PLANK_INSET_PIXELS + (STAMP_ROWS - 1) * TILE_SPRITE_SIZE;
        final float worldX = (float) (stampLeft / TILE_SPRITE_SIZE);
        final float worldY = (rows - 1) - (float) (stampBottomRowTop / TILE_SPRITE_SIZE);
        getScreenPixelGrid().place(spriteGeometry, worldX, worldY, Z_DEPTH_PLATFORM);
    }

    @Override
    public void holdStill() {
        drawnFrom = position;
    }

    @Override
    public void carry(final LevelScenePlayer player) {
        if (!riders.contains(player)) {
            riders.add(player);
        }
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(position, PLANK);
    }

    @Override
    public void onCollisionWith(final LevelScenePlayer player) {
        // Nothing: the platform's contact with the players is made in its own update.
    }

    @Override
    public boolean canBeStomped() {
        return false;
    }

    /** Finds the cable under the stamp's center and puts the plank's center on it, once. */
    private void boardTheCable() {
        if (state != null) {
            return;
        }
        if (cableNetwork == null) {
            cableNetwork = new LevelSceneCableNetwork(
                gameEngine.getLevelScene().getLandDecorationsLayer(),
                gameEngine.getCollisionGrid()
            );
        }
        final Coordinates stampCenter = Coordinates.of(
            offset.x() * TILE_SPRITE_SIZE + STAMP_COLUMNS * TILE_SPRITE_SIZE / 2,
            offset.y() * TILE_SPRITE_SIZE + STAMP_ROWS * TILE_SPRITE_SIZE / 2
        );
        route = cableRouteTracer.trace(cableNetwork, stampCenter).filter(found -> found.size() > 1).orElse(null);
        if (route == null) {
            state = STILL;
            return;
        }
        pointIndex = route.startIndex();
        direction = route.firstDirection();
        position = plankAt(route.pointAt(pointIndex));
        state = route.startsAtOnce() ? RIDING : WAITING;
    }

    private void ride() {
        int next = pointIndex + direction;
        if (route.loop()) {
            next = Math.floorMod(next, route.size());
        } else if (next < 0 || next >= route.size()) {
            final boolean cog = next < 0 ? route.cogAtStart() : route.cogAtEnd();
            if (!cog) {
                state = FALLING;
                velocity = FixedPointVelocity.STILL;
                return;
            }
            direction = -direction;
            next = pointIndex + direction;
        }
        final Coordinates from = route.pointAt(pointIndex);
        final Coordinates to = route.pointAt(next);
        velocity = new FixedPointVelocity(
            (to.x() - from.x()) * FIXED_POINT_PER_PIXEL,
            (to.y() - from.y()) * FIXED_POINT_PER_PIXEL
        );
        pointIndex = next;
        position = plankAt(to);
    }

    private void fall() {
        velocity = velocity.plusY(FALL_ACCELERATION);
        if (velocity.y() > MAX_FALL_FIXED_POINT) {
            velocity = velocity.withY(MAX_FALL_FIXED_POINT);
        }
        position = position.stepped(velocity);
    }

    /** The plank's top-left corner when its center is on {@code point}. */
    private PixelPosition plankAt(final Coordinates point) {
        return new PixelPosition(point.x() - PLANK_WIDTH_PIXELS / 2.0, point.y() - PLANK_HEIGHT_PIXELS / 2.0);
    }

    private List<LevelScenePlayer> levelScenePlayers() {
        final List<LevelScenePlayer> players = new ArrayList<>();
        gameEngine.getAllPlayers().forEach(player -> {
            if (player instanceof final LevelScenePlayer levelScenePlayer) {
                players.add(levelScenePlayer);
            }
        });
        return players;
    }

    private Geometry buildSprite() {
        final int width = SPRITE.width();
        final int[] pixels = new int[width * SPRITE.height()];
        for (int row = 0; row < tiles.length; row++) {
            for (int column = 0; column < tiles[row].length; column++) {
                final int[] part = tiles[row][column] == null ? null : tiles[row][column].getArgbData();
                if (part == null) {
                    continue;
                }
                for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
                    System.arraycopy(
                        part,
                        y * TILE_SPRITE_SIZE,
                        pixels,
                        (row * TILE_SPRITE_SIZE + y) * width + column * TILE_SPRITE_SIZE,
                        TILE_SPRITE_SIZE
                    );
                }
            }
        }
        return fromTexture(gameEngine.getAssetManager(), loadTexture(pixels, SPRITE), SPRITE_DIMENSIONS);
    }
}
