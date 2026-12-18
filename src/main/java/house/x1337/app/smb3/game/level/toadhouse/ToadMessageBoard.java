package house.x1337.app.smb3.game.level.toadhouse;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.BakedLayerEraser;
import house.x1337.app.smb3.game.text.DialogFont;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.DefaultResourceLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_TOAD_MESSAGE_BOARD;
import static house.x1337.app.smb3.game.engine.fade.FadingEngine.BACKGROUND;

/**
 * Draws {@link ToadMessage} on the green message board, in front of the scene's tiles and behind every sprite. The
 * board stands {@value #LEFT_CELLS} cells from the scene's left edge, its bottom {@value #BOTTOM_CELLS} cells above the
 * scene's bottom, where it shows on the screen of a Toad House scrolled to its bottom.
 *
 * <p>The board replaces the tiles it covers: as each of its rows appears, the tile layers are cleared under it, so its
 * transparent pixels show the backdrop, not the tiles. The letters are written over the board in the dialog font.
 */
@Slf4j
@RequiredArgsConstructor
public final class ToadMessageBoard implements GameRenderer {
    static final String BOARD = "classpath:sprites/npc/toad/message_board.png";
    static final int WIDTH = 136;
    static final int HEIGHT = 64;
    static final int ROW_HEIGHT = 8;
    static final int TEXT_LEFT = 8;
    static final int TEXT_TOP = 8;
    static final float LEFT_CELLS = 4;
    static final float BOTTOM_CELLS = 5;

    private final int[] board = read();
    private final ToadMessage message;
    private final DialogFont font;

    private Geometry sprite;
    private LevelSceneDimensions dimensions;
    private Node rootNode;
    private int boardRowsShown = -1;
    private int boardTop;
    private int lettersShown = -1;

    public void show(final GameEngine gameEngine) {
        sprite = fromTexture(
            gameEngine.getAssetManager(),
            loadTexture(paint(), new DimensionsPixels(WIDTH, HEIGHT)),
            new Dimensions("ToadMessageBoard", (float) WIDTH / TILE_SPRITE_SIZE, (float) HEIGHT / TILE_SPRITE_SIZE)
        );
        WorldOffset.of(LEFT_CELLS, BOTTOM_CELLS, Z_DEPTH_TOAD_MESSAGE_BOARD)
            .applyTo(sprite, gameEngine.getScreenPixelGrid());
        rootNode = gameEngine.getRootNode();
        dimensions = gameEngine.getLevelScene().getDimensions();
        boardTop = (int) ((dimensions.rows() - BOTTOM_CELLS) * TILE_SPRITE_SIZE) - HEIGHT;
        sprite.setUserData(BACKGROUND, true);
        rootNode.attachChild(sprite);
        eraseTilesUnderRows(0);
        remember();
    }

    /** Repaints the board when the message has moved on since it was last drawn. */
    public void update() {
        if (sprite == null
            || boardRowsShown == message.getBoardRowsShown() && lettersShown == message.getLettersShown()) {
            return;
        }
        sprite.getMaterial().setTexture("ColorMap", loadTexture(paint(), new DimensionsPixels(WIDTH, HEIGHT)));
        eraseTilesUnderRows(boardRowsShown);
        remember();
    }

    /** Clears every tile layer under the board rows shown since {@code from}. */
    private void eraseTilesUnderRows(final int from) {
        final int to = message.getBoardRowsShown();
        if (to <= from) {
            return;
        }
        final BakedLayerEraser eraser = new BakedLayerEraser();
        final int left = (int) (LEFT_CELLS * TILE_SPRITE_SIZE);
        for (final LevelSceneLayerType layer : LevelSceneLayerType.values()) {
            eraser.erase(
                rootNode.getChild(layer.getLayerName()),
                dimensions,
                left,
                boardTop + from * ROW_HEIGHT,
                WIDTH,
                (to - from) * ROW_HEIGHT
            );
        }
    }

    public void detach() {
        if (sprite != null) {
            sprite.removeFromParent();
        }
    }

    /** @return the board's pixels, row by row from the top: the rows shown so far and the letters written on them */
    int[] paint() {
        final int[] pixels = new int[WIDTH * HEIGHT];
        System.arraycopy(board, 0, pixels, 0, message.getBoardRowsShown() * ROW_HEIGHT * WIDTH);
        for (int index = 0; index < message.getLettersShown(); index++) {
            font.write(
                pixels,
                WIDTH,
                message.letterAt(index),
                TEXT_LEFT + index % ToadMessage.COLUMNS * DialogFont.GLYPH_SIZE,
                TEXT_TOP + index / ToadMessage.COLUMNS * DialogFont.GLYPH_SIZE
            );
        }
        return pixels;
    }

    private void remember() {
        boardRowsShown = message.getBoardRowsShown();
        lettersShown = message.getLettersShown();
    }

    private int[] read() {
        try (InputStream input = new DefaultResourceLoader().getResource(BOARD).getInputStream()) {
            final BufferedImage image = ImageIO.read(input);
            return image.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
        } catch (final IOException | RuntimeException e) {
            log.error("Failed to load Toad's message board image: {}", BOARD, e);
            return new int[WIDTH * HEIGHT];
        }
    }
}
