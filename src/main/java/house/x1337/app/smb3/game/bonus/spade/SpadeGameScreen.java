package house.x1337.app.smb3.game.bonus.spade;

import com.jme3.asset.AssetManager;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.VertexBuffer.Type;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture.WrapAxis;
import com.jme3.texture.Texture.WrapMode;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PlayerIdentityType;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.resource.SpadeGamePrizeImageResource;
import house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.text.DialogFont;
import house.x1337.app.smb3.model.EnumeratedImageResource;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.util.GameRenderer;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.LUIGI;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.BIG;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.BIG_LUIGI;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.RACCOON;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.RACCOON_LUIGI;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.SMALL;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.SMALL_LUIGI;

/**
 * What the spade game draws, fixed to the screen: the instruction room (the room with the player's picture, Toad, and
 * the box with the instructions typed so far), then the roulette (three bands of the picture strip, each scrolled by
 * its band, under the frame, and the prize's "n UP"). The node follows the camera, so its children are placed in
 * screen pixels. See kb/spade-game.md, "Drawing".
 */
@Prototype
@RequiredArgsConstructor
public class SpadeGameScreen implements GameRenderer {
    static final String NODE_NAME = "SpadeGameScreen";
    static final int SCREEN_WIDTH = 256;
    static final int TOAD_X = 192;
    static final int TOAD_Y = 97;
    static final int BOX_X = 32;
    static final int BOX_Y = 41;
    static final int BOX_ROW_HEIGHT = 8;
    static final int TEXT_INSET = 8;
    static final int TEXT_COLOUR = DialogFont.BLACK;
    static final int STRIP_TOP = 34;
    static final List<Integer> BAND_TOPS = List.of(34, 87, 140);
    static final int BANDS_BOTTOM = 192;
    static final int PRIZE_DIGIT_X = 112;
    static final int PRIZE_UP_X = 124;
    static final int PRIZE_SPRITE_OFFSET = 1;
    private static final float ROOM_Z = 0.1f;
    private static final float BOX_Z = 0.15f;
    private static final float TOAD_Z = 0.2f;
    private static final float BAND_Z = 0.1f;
    private static final float FRAME_Z = 0.3f;
    private static final float PRIZE_Z = 0.4f;
    private static final float HALF_SCREEN_WIDTH = VIEWPORT_TILES_X / 2f;
    private static final float HALF_SCREEN_HEIGHT = GAME_TILES_Y / 2f;

    @Getter
    private final Node node = new Node(NODE_NAME);
    private final Node roomNode = new Node(NODE_NAME + "Room");
    private final Node rouletteNode = new Node(NODE_NAME + "Roulette");
    private final List<Geometry> bandGeometries = new ArrayList<>();
    private final DialogFont font = new DialogFont();
    private final AssetManager assetManager;
    private final ScreenPixelGrid screenPixelGrid;
    private final PlayerMode mode;
    private final PlayerIdentityType player;
    private final SpadeGameRoom room;
    private final SpadeGameRoulette roulette;

    @Value("house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource")
    private EnumeratedImageResource<SpadeGameRoomImageResource> roomImages;

    @Value("house.x1337.app.smb3.enumeration.resource.SpadeGamePrizeImageResource")
    private EnumeratedImageResource<SpadeGamePrizeImageResource> prizeImages;

    @Value("classpath:/sprites/bonus/spade/room/toad.png")
    private ImageResource toadImage;

    @Value("classpath:/sprites/bonus/spade/room/instruction_box.png")
    private ImageResource boxImage;

    @Value("classpath:/sprites/bonus/spade/roulette/strip.png")
    private ImageResource stripImage;

    @Value("classpath:/sprites/bonus/spade/roulette/frame.png")
    private ImageResource frameImage;

    @Value("classpath:/sprites/object/card/lives_bonus/up.png")
    private ImageResource upImage;

    private Geometry box;
    private Geometry prizeDigit;
    private Geometry prizeUp;
    private int boxRowsDrawn = -1;
    private int lettersDrawn = -1;

    @PostConstruct
    void build() {
        buildTheRoom();
        buildTheRoulette();
        node.attachChild(roomNode);
        rouletteNode.setCullHint(CullHint.Always);
        node.attachChild(rouletteNode);
        update();
    }

    /** From now on the roulette shows in place of the room. */
    public void showTheRoulette() {
        roomNode.setCullHint(CullHint.Always);
        rouletteNode.setCullHint(CullHint.Inherit);
        update();
    }

    /** Keeps the node on the camera and shows the game as it stands. */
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
     * @return the room picture for a power-up: small and raccoon have their own, every other one is the big one, in
     *         Luigi's colours for Luigi
     */
    SpadeGameRoomImageResource roomPictureOf(
        final PlayerMode playerMode,
        final PlayerIdentityType identity
    ) {
        final boolean luigi = identity == LUIGI;
        return switch (playerMode) {
            case RACCOON -> luigi ? RACCOON_LUIGI : RACCOON;
            case SHRUNK -> luigi ? SMALL_LUIGI : SMALL;
            case FIRE, NORMAL, TANOOKI -> luigi ? BIG_LUIGI : BIG;
        };
    }

    private void buildTheRoom() {
        roomNode.attachChild(picture(roomImages.select(roomPictureOf(mode, player)), 0, 0, ROOM_Z));
        roomNode.attachChild(picture(toadImage, TOAD_X, TOAD_Y, TOAD_Z));
        final DimensionsPixels size = boxImage.getDimensions();
        box = fromTexture(assetManager, boxTexture(), dimensionsOf(size.width(), size.height()));
        place(box, BOX_X, BOX_Y, size.height(), BOX_Z);
        roomNode.attachChild(box);
    }

    private void buildTheRoulette() {
        final Texture strip = stripImage.asTexture();
        strip.setWrap(WrapAxis.S, WrapMode.Repeat);
        for (int band = 0; band < BAND_TOPS.size(); band++) {
            final int top = BAND_TOPS.get(band);
            final int height = bandBottom(band) - top;
            final Geometry geometry = fromTexture(assetManager, strip, dimensionsOf(SCREEN_WIDTH, height));
            place(geometry, 0, top, height, BAND_Z);
            bandGeometries.add(geometry);
            rouletteNode.attachChild(geometry);
        }
        rouletteNode.attachChild(picture(frameImage, 0, 0, FRAME_Z));
        prizeUp = picture(upImage, PRIZE_UP_X, 0, PRIZE_Z);
        prizeUp.setCullHint(CullHint.Always);
        rouletteNode.attachChild(prizeUp);
    }

    private void update() {
        updateTheBox();
        for (int band = 0; band < bandGeometries.size(); band++) {
            scroll(bandGeometries.get(band), band, roulette.getBands().get(band).getPixel());
        }
        updateThePrize();
    }

    private void updateTheBox() {
        final int rows = room.getBoxRowsShown();
        final int letters = room.getLettersShown();
        if (rows == boxRowsDrawn && letters == lettersDrawn) {
            return;
        }
        boxRowsDrawn = rows;
        lettersDrawn = letters;
        box.getMaterial().setTexture("ColorMap", boxTexture());
    }

    private Texture boxTexture() {
        final DimensionsPixels size = boxImage.getDimensions();
        final int[] pixels = new int[size.width() * size.height()];
        final int shownHeight = Math.clamp((long) Math.max(boxRowsDrawn, 0) * BOX_ROW_HEIGHT, 0, size.height());
        System.arraycopy(boxImage.getRgbData(), 0, pixels, 0, shownHeight * size.width());
        int left = Math.max(lettersDrawn, 0);
        for (int line = 0; line < SpadeGameRoom.TEXT.size() && left > 0; line++) {
            final String text = SpadeGameRoom.TEXT.get(line);
            for (int column = 0; column < text.length() && left > 0; column++, left--) {
                font.write(
                    pixels,
                    size.width(),
                    text.charAt(column),
                    TEXT_INSET + column * DialogFont.GLYPH_SIZE,
                    TEXT_INSET + line * DialogFont.GLYPH_SIZE,
                    TEXT_COLOUR
                );
            }
        }
        return loadTexture(pixels, size);
    }

    /** Shows the strip on the band from column {@code pixel} on, wrapping round its end. */
    private void scroll(
        final Geometry geometry,
        final int band,
        final int pixel
    ) {
        final int stripHeight = stripImage.getDimensions().height();
        final int top = BAND_TOPS.get(band) - STRIP_TOP;
        final int bottom = bandBottom(band) - STRIP_TOP;
        final float left = (float) pixel / RouletteBand.STRIP_WIDTH;
        final float right = (float) (pixel + SCREEN_WIDTH) / RouletteBand.STRIP_WIDTH;
        final float lower = 1f - (float) bottom / stripHeight;
        final float upper = 1f - (float) top / stripHeight;
        final VertexBuffer coordinates = geometry.getMesh().getBuffer(Type.TexCoord);
        final FloatBuffer data = (FloatBuffer) coordinates.getData();
        data.clear();
        data.put(new float[] {
            left, lower,
            right, lower,
            right, upper,
            left, upper
        });
        data.flip();
        coordinates.updateData(data);
    }

    private int bandBottom(final int band) {
        return band + 1 < BAND_TOPS.size() ? BAND_TOPS.get(band + 1) : BANDS_BOTTOM;
    }

    private void updateThePrize() {
        if (roulette.findPrize().isEmpty()) {
            return;
        }
        final SpadeGamePrize prize = roulette.findPrize().get();
        if (prizeDigit == null) {
            final SpadeGamePrizeImageResource digit = Arrays.stream(SpadeGamePrizeImageResource.values())
                .filter(candidate -> candidate.getLives() == prize.getLives())
                .findFirst()
                .orElseThrow();
            prizeDigit = picture(prizeImages.select(digit), PRIZE_DIGIT_X, 0, PRIZE_Z);
            rouletteNode.attachChild(prizeDigit);
            prizeUp.setCullHint(CullHint.Inherit);
        }
        final int y = prize.getY() + PRIZE_SPRITE_OFFSET;
        place(prizeDigit, PRIZE_DIGIT_X, y, TILE_SPRITE_SIZE, PRIZE_Z);
        place(prizeUp, PRIZE_UP_X, y, TILE_SPRITE_SIZE, PRIZE_Z);
    }

    private Geometry picture(
        final ImageResource image,
        final int x,
        final int y,
        final float z
    ) {
        final DimensionsPixels size = image.getDimensions();
        final Geometry geometry = fromTexture(
            assetManager,
            image.asTexture(),
            dimensionsOf(size.width(), size.height())
        );
        place(geometry, x, y, size.height(), z);
        return geometry;
    }

    private Dimensions dimensionsOf(
        final int widthPixels,
        final int heightPixels
    ) {
        return new Dimensions(
            NODE_NAME,
            (float) widthPixels / TILE_SPRITE_SIZE,
            (float) heightPixels / TILE_SPRITE_SIZE
        );
    }

    private void place(
        final Geometry geometry,
        final int x,
        final int y,
        final int heightPixels,
        final float z
    ) {
        geometry.setLocalTranslation(
            (float) x / TILE_SPRITE_SIZE,
            GAME_TILES_Y - (float) (y + heightPixels) / TILE_SPRITE_SIZE,
            z
        );
    }
}
