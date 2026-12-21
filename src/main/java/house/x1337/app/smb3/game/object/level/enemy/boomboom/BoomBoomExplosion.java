package house.x1337.app.smb3.game.object.level.enemy.boomboom;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;

/**
 * Boom Boom's explosion: eight stars thrown out from one point in a circle that spreads ever more slowly, each star
 * changing colour every few ticks, gone after {@value #TICKS} ticks. See kb/boom-boom.md, "The explosion".
 */
public final class BoomBoomExplosion implements GameRenderer {
    static final int TICKS = 63;
    static final int COLOUR_TICKS = 4;
    static final int SUB_PIXELS = 16;
    private static final int[] SPEEDS = {-32, -23, 0, 23, 32, 23, 0, -23};
    private static final int X_SPEED_SHIFT = 2;
    private static final int[] MOVE_MASKS = {7, 3, 1, 0};
    private static final int TICKS_PER_MASK = 16;
    private static final Dimensions STAR_DIMENSIONS = new Dimensions(
        "BoomBoomStar",
        TILE_SIZE_GAME_UNITS / 2,
        TILE_SIZE_GAME_UNITS
    );

    private final Node rootNode;
    private final ScreenPixelGrid screenPixelGrid;
    private final Texture[] colours;
    private final int rows;
    private final float depth;
    private final Geometry[] stars = new Geometry[SPEEDS.length];
    private final double[] xs = new double[SPEEDS.length];
    private final double[] ys = new double[SPEEDS.length];
    @Getter
    private int ticks = TICKS;

    /**
     * @param x the stars' starting point, in level pixels
     * @param y the stars' starting point, in level pixels
     */
    public BoomBoomExplosion(
        final AssetManager assetManager,
        final Node rootNode,
        final ScreenPixelGrid screenPixelGrid,
        final Texture[] colours,
        final int rows,
        final float depth,
        final double x,
        final double y
    ) {
        this.rootNode = rootNode;
        this.screenPixelGrid = screenPixelGrid;
        this.colours = colours;
        this.rows = rows;
        this.depth = depth;
        for (int star = 0; star < stars.length; star++) {
            xs[star] = x;
            ys[star] = y;
            stars[star] = fromTexture(assetManager, colours[star % colours.length], STAR_DIMENSIONS);
            rootNode.attachChild(stars[star]);
        }
        place(0);
    }

    /** @param frame the level's tick count, which drives the stars' colours */
    public void tick(final int frame) {
        if (isOver()) {
            return;
        }
        final int mask = MOVE_MASKS[ticks / TICKS_PER_MASK % MOVE_MASKS.length];
        if ((frame & mask) == 0) {
            for (int star = 0; star < stars.length; star++) {
                xs[star] += (double) xSpeedOf(star) / SUB_PIXELS;
                ys[star] += (double) SPEEDS[star] / SUB_PIXELS;
            }
        }
        ticks--;
        if (isOver()) {
            detach();
            return;
        }
        place(frame);
    }

    public boolean isOver() {
        return ticks == 0;
    }

    public void detach() {
        for (final Geometry star : stars) {
            rootNode.detachChild(star);
        }
    }

    /** @return star {@code star}'s horizontal speed: the vertical speeds turned a quarter of the circle */
    int xSpeedOf(final int star) {
        return SPEEDS[(star + X_SPEED_SHIFT) % SPEEDS.length];
    }

    double xOf(final int star) {
        return xs[star];
    }

    double yOf(final int star) {
        return ys[star];
    }

    private void place(final int frame) {
        for (int star = 0; star < stars.length; star++) {
            stars[star].getMaterial().setTexture("ColorMap", colours[(frame / COLOUR_TICKS + star) % colours.length]);
            screenPixelGrid.place(
                stars[star],
                (float) (xs[star] / TILE_SPRITE_SIZE),
                rows - (float) ((ys[star] + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE),
                depth
            );
        }
    }
}
