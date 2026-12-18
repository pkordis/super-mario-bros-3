package house.x1337.app.smb3.game.level.toadhouse;

import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.DefaultResourceLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Predicate;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static java.lang.Math.*;

/**
 * Toad, standing where his spawn point puts him. He touches nothing and nothing touches him; each frame he turns to the
 * side the player is on, and when there is no ground under his feet he falls under the objects' gravity, at most
 * {@value #MAXIMUM_FALL_SPEED} px a frame, onto the next ground below. See kb/toad-house.md, "Toad".
 */
@Slf4j
@Getter
public final class ToadNpc implements GameRenderer {
    static final String SPRITE = "classpath:sprites/npc/toad/standing.png";
    static final int WIDTH = TILE_SPRITE_SIZE;
    static final int HEIGHT = 2 * TILE_SPRITE_SIZE;
    static final double GRAVITY = 3.0 / 16;
    static final double MAXIMUM_FALL_SPEED = 4.0;

    private final Predicate<Coordinates> groundAt;
    private double x;
    private double y;
    private double yVelocity;
    private boolean facingRight;
    private Geometry sprite;
    private Texture facingLeftTexture;
    private Texture facingRightTexture;
    private int sceneRows;

    /**
     * @param upperCell the cell of Toad's head; he stands on the cell below
     * @param groundAt  whether a cell is ground he can stand on
     */
    public ToadNpc(
        final Coordinates upperCell,
        final Predicate<Coordinates> groundAt
    ) {
        this.x = upperCell.x() * TILE_SPRITE_SIZE;
        this.y = upperCell.y() * TILE_SPRITE_SIZE;
        this.groundAt = groundAt;
    }

    /** Draws Toad in the running scene. */
    public void show(final GameEngine gameEngine) {
        final int[] pixels = readSprite();
        final DimensionsPixels size = new DimensionsPixels(WIDTH, HEIGHT);
        facingLeftTexture = loadTexture(pixels, size);
        facingRightTexture = loadTexture(mirrored(pixels), size);
        sceneRows = gameEngine.getLevelScene().getDimensions().rows();
        sprite = fromTexture(gameEngine.getAssetManager(), facingLeftTexture, new Dimensions("Toad", 1f, 2f));
        gameEngine.getRootNode().attachChild(sprite);
        place(gameEngine);
    }

    public void detach() {
        if (sprite != null) {
            sprite.removeFromParent();
        }
    }

    /** One frame: face the player and fall when nothing is underfoot. */
    public void tick(final Player player) {
        if (player instanceof final LevelScenePlayer levelPlayer) {
            facingRight = levelPlayer.getPosition().getX() > x;
        }
        fall();
    }

    public void place(final GameEngine gameEngine) {
        if (sprite == null) {
            return;
        }
        final Material material = sprite.getMaterial();
        material.setTexture("ColorMap", facingRight ? facingRightTexture : facingLeftTexture);
        WorldOffset.of(
            (float) (x / TILE_SPRITE_SIZE),
            sceneRows - (float) ((y + HEIGHT) / TILE_SPRITE_SIZE),
            Z_DEPTH_ENEMY
        ).applyTo(sprite, gameEngine.getScreenPixelGrid());
    }

    private void fall() {
        if (yVelocity == 0 && isOnGround(y)) {
            return;
        }
        yVelocity = clamp(yVelocity + GRAVITY, 0, MAXIMUM_FALL_SPEED);
        final double feetBefore = y + HEIGHT;
        final double feetAfter = feetBefore + yVelocity;
        final int column = (int) floor((x + WIDTH / 2.0) / TILE_SPRITE_SIZE);
        for (int row = (int) ceil(feetBefore / TILE_SPRITE_SIZE); row * TILE_SPRITE_SIZE <= feetAfter; row++) {
            if (groundAt.test(Coordinates.of(column, row))) {
                y = row * TILE_SPRITE_SIZE - HEIGHT;
                yVelocity = 0;
                return;
            }
        }
        y += yVelocity;
    }

    private boolean isOnGround(final double top) {
        final double feet = top + HEIGHT;
        if (feet % TILE_SPRITE_SIZE != 0) {
            return false;
        }
        final int column = (int) floor((x + WIDTH / 2.0) / TILE_SPRITE_SIZE);
        return groundAt.test(Coordinates.of(column, (int) (feet / TILE_SPRITE_SIZE)));
    }

    private int[] readSprite() {
        try (InputStream input = new DefaultResourceLoader().getResource(SPRITE).getInputStream()) {
            final BufferedImage image = ImageIO.read(input);
            return image.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
        } catch (final IOException | RuntimeException e) {
            log.error("Failed to load Toad's sprite: {}", SPRITE, e);
            return new int[WIDTH * HEIGHT];
        }
    }

    private int[] mirrored(final int[] pixels) {
        final int[] mirror = new int[pixels.length];
        for (int row = 0; row < HEIGHT; row++) {
            for (int column = 0; column < WIDTH; column++) {
                mirror[row * WIDTH + WIDTH - 1 - column] = pixels[row * WIDTH + column];
            }
        }
        return mirror;
    }
}
