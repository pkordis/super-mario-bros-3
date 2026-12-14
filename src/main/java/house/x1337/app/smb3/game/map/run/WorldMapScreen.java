package house.x1337.app.smb3.game.map.run;

import com.jme3.asset.AssetManager;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.round;

/**
 * What the world map draws fixed to the screen, over the map: the frame around the map's window, and the world
 * intro's card and stars. The node follows the camera, so its children are placed in screen pixels. See
 * kb/world-map-runtime.md, "The frame" and "The world intro".
 *
 * <p>The frame leaves the map a window of 14 by 9 and a half cells, {@value #WINDOW_LEFT} pixels from the left of the
 * screen, {@value #WINDOW_RIGHT_MARGIN} from its right and {@value #WINDOW_TOP} from its top. Its bottom edge covers
 * the lower half of the map's last row.
 */
public final class WorldMapScreen implements GameRenderer {
    public static final int WINDOW_LEFT = 16;
    public static final int WINDOW_TOP = 32;
    public static final int WINDOW_RIGHT_MARGIN = 16;
    public static final float FRAME_Z = 0.4f;
    static final String NODE_NAME = "WorldMapScreen";
    static final String FRAME_PATH = "sprites/map/border/frame.png";
    static final String STAR_PATH = "sprites/map/intro/star/frame_%d.png";
    private static final int STARS = 8;
    private static final float CARD_Z = 0.3f;
    private static final float STAR_Z = 0.35f;
    private static final float HALF_SCREEN_WIDTH = VIEWPORT_TILES_X / 2f;
    private static final float HALF_SCREEN_HEIGHT = GAME_TILES_Y / 2f;

    @Getter
    private final Node node = new Node(NODE_NAME);
    private final WorldMapIntroCard introCard = new WorldMapIntroCard();
    private final List<Geometry> stars = new ArrayList<>();
    private final Texture[] starFrames;
    private final Geometry card;
    private final WorldMapIntro intro;
    private final CardText cardText;
    private final ScreenPixelGrid screenPixelGrid;
    private int cardStripsShown = -1;

    /**
     * @param cardText what the intro's card says, read once when the screen is built
     */
    public WorldMapScreen(
        final AssetManager assetManager,
        final ScreenPixelGrid screenPixelGrid,
        final WorldMapIntro intro,
        final CardText cardText
    ) {
        this.screenPixelGrid = screenPixelGrid;
        this.intro = intro;
        this.cardText = cardText;
        final Geometry frame = fromTexture(
            assetManager,
            loadTexture(assetManager, FRAME_PATH),
            new Dimensions(NODE_NAME, VIEWPORT_TILES_X, GAME_TILES_Y)
        );
        frame.setLocalTranslation(0, 0, FRAME_Z);
        node.attachChild(frame);

        card = fromTexture(assetManager, cardTexture(0), new Dimensions(
            NODE_NAME,
            (float) WorldMapIntroCard.WIDTH / TILE_SPRITE_SIZE,
            (float) WorldMapIntroCard.HEIGHT / TILE_SPRITE_SIZE
        ));
        place(card, of(WorldMapIntroCard.SCREEN_X, WorldMapIntroCard.SCREEN_Y), WorldMapIntroCard.HEIGHT, CARD_Z);
        node.attachChild(card);

        starFrames = new Texture[] {
            loadTexture(assetManager, STAR_PATH.formatted(0)),
            loadTexture(assetManager, STAR_PATH.formatted(1))
        };
        for (int star = 0; star < STARS; star++) {
            final Geometry geometry = fromTexture(assetManager, starFrames[0], new Dimensions(NODE_NAME, 1, 1));
            geometry.setCullHint(CullHint.Always);
            stars.add(geometry);
            node.attachChild(geometry);
        }
        update();
    }

    /** Keeps the node on the camera and shows the intro as it stands. */
    public void follow(final Vector3f cameraPosition) {
        screenPixelGrid.place(
            node,
            cameraPosition.x - HALF_SCREEN_WIDTH,
            cameraPosition.y - HALF_SCREEN_HEIGHT,
            0
        );
        update();
    }

    /**
     * @param mapPixel a point on the map, in pixels from its top left corner
     * @param rows     the map's height in cells
     * @return where the point is on the screen, in pixels from its top left corner
     */
    public Coordinates toScreen(
        final Coordinates mapPixel,
        final Vector3f cameraPosition,
        final int rows
    ) {
        final float screenLeft = (cameraPosition.x - HALF_SCREEN_WIDTH) * TILE_SPRITE_SIZE;
        final float screenTop = (rows - cameraPosition.y - HALF_SCREEN_HEIGHT) * TILE_SPRITE_SIZE;
        return of(round(mapPixel.x() - screenLeft), round(mapPixel.y() - screenTop));
    }

    private void update() {
        if (intro.isCardShown()) {
            card.setCullHint(CullHint.Inherit);
            if (intro.getCardStripsWiped() != cardStripsShown) {
                card.getMaterial().setTexture("ColorMap", cardTexture(intro.getCardStripsWiped()));
            }
        } else {
            card.setCullHint(CullHint.Always);
        }
        final List<Coordinates> positions = intro.getStars();
        for (int star = 0; star < stars.size(); star++) {
            final Geometry geometry = stars.get(star);
            if (star >= positions.size()) {
                geometry.setCullHint(CullHint.Always);
                continue;
            }
            geometry.setCullHint(CullHint.Inherit);
            geometry.getMaterial().setTexture("ColorMap", starFrames[intro.getStarFrame()]);
            place(geometry, positions.get(star), WorldMapStars.STAR_PIXELS, STAR_Z);
        }
    }

    private Texture cardTexture(final int stripsWiped) {
        cardStripsShown = stripsWiped;
        final int[] pixels = introCard.draw(
            cardText.name(),
            cardText.world(),
            cardText.lives(),
            cardText.mode(),
            stripsWiped
        );
        return loadTexture(pixels, new DimensionsPixels(WorldMapIntroCard.WIDTH, WorldMapIntroCard.HEIGHT));
    }

    private void place(
        final Geometry geometry,
        final Coordinates screenPixel,
        final int heightPixels,
        final float z
    ) {
        geometry.setLocalTranslation(
            (float) screenPixel.x() / TILE_SPRITE_SIZE,
            GAME_TILES_Y - (float) (screenPixel.y() + heightPixels) / TILE_SPRITE_SIZE,
            z
        );
    }

    /** What the intro's card says: the player's name and lives, the world and the player's power-up. */
    public record CardText(String name, int world, int lives, PlayerMode mode) {
    }
}
