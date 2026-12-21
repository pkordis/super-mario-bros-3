package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelNumberOverlay;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.springframework.core.io.DefaultResourceLoader;

import javax.imageio.ImageIO;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;

/**
 * Draws a run's map one layer at a time, as the editor shows it: Level numbers over Paths and Levels, a cleared Level
 * tile's picture instead, and the NPCs that never move.
 */
public final class WorldMapPicture {
    private final LevelNumberOverlay levelNumberOverlay = new LevelNumberOverlay();
    private final Map<Integer, BufferedImage> tileImages = new HashMap<>();
    private final Map<String, BufferedImage> panelImages = new HashMap<>();

    public BufferedImage drawLayer(
        final WorldMapRun run,
        final WorldMapLayerType type
    ) {
        final BufferedImage image = blankImage(run.getWorldMap().getDimensions());
        final Graphics2D graphics = image.createGraphics();
        try {
            final Tile[][] tiles = run.getWorldMap().getLayer(type).getTiles();
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    drawTile(graphics, tiles[row][column], column * TILE_SPRITE_SIZE, row * TILE_SPRITE_SIZE);
                }
            }
            if (type == PATHS_AND_LEVELS) {
                drawLevelNumbers(graphics, run, tiles);
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    /** Draws the still NPCs the map shows, opened locks left out. */
    public BufferedImage drawNonPlayableCharacters(final WorldMapRun run) {
        return drawNonPlayableCharacters(run, run::showsStill);
    }

    public BufferedImage drawNonPlayableCharacters(
        final WorldMapRun run,
        final Predicate<WorldMapNpc> drawn
    ) {
        final BufferedImage image = blankImage(run.getWorldMap().getDimensions());
        final Graphics2D graphics = image.createGraphics();
        try {
            for (final WorldMapNpc npc : run.getStillNonPlayableCharacters().stream().filter(drawn).toList()) {
                final EnemyStamp stamp = npc.stamp();
                final PixelArea bounds = stamp.boundsOf(npc.placement());
                for (int row = 0; row < stamp.getRows(); row++) {
                    for (int column = 0; column < stamp.getColumns(); column++) {
                        final int x = bounds.x() + column * TILE_SPRITE_SIZE;
                        final int y = bounds.y() + row * TILE_SPRITE_SIZE;
                        drawTile(graphics, stamp.tileAt(of(column, row)), x, y);
                    }
                }
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private void drawLevelNumbers(
        final Graphics2D graphics,
        final WorldMapRun run,
        final Tile[][] tiles
    ) {
        for (final Level level : run.getLevels()) {
            final Coordinates cell = level.getCell();
            if (level.getAnchor() != TILE || !run.isOnTheMap(cell)) {
                continue;
            }
            final Optional<ClearedPanel> clearedPanel = run.findClearedPanelOf(level);
            final Tile tile = tiles[cell.y()][cell.x()];
            final int x = cell.x() * TILE_SPRITE_SIZE;
            final int y = cell.y() * TILE_SPRITE_SIZE;
            if (clearedPanel.isPresent()) {
                drawInsteadOfTile(graphics, panelImages.computeIfAbsent(clearedPanel.get().path(), this::readImage),
                    x, y);
            } else if (levelNumberOverlay.isDrawable(level.getNumber()) && tile != null && tile.getType() != null
                && tile.getType().isNumberedLevelTile()) {
                graphics.drawImage(levelNumberOverlay.imageOf(level.getNumber()), x, y, null);
            }
        }
    }

    private void drawInsteadOfTile(
        final Graphics2D graphics,
        final BufferedImage picture,
        final int x,
        final int y
    ) {
        final Composite composite = graphics.getComposite();
        graphics.setComposite(AlphaComposite.Src);
        graphics.drawImage(picture, x, y, null);
        graphics.setComposite(composite);
    }

    private void drawTile(
        final Graphics2D graphics,
        final Tile tile,
        final int x,
        final int y
    ) {
        if (tile == null || tile == NULL_TILE || tile.getDisplayArgbData() == null) {
            return;
        }
        graphics.drawImage(tileImages.computeIfAbsent(tile.getId(), id -> tile.toImage()), x, y, null);
    }

    private BufferedImage readImage(final String path) {
        try (final InputStream input = new DefaultResourceLoader().getResource("classpath:/" + path).getInputStream()) {
            return ImageIO.read(input);
        } catch (final IOException e) {
            throw new UncheckedIOException("Cannot read " + path, e);
        }
    }

    private BufferedImage blankImage(final WorldMapDimensions dimensions) {
        return new BufferedImage(
            dimensions.columns() * TILE_SPRITE_SIZE,
            dimensions.rows() * TILE_SPRITE_SIZE,
            TYPE_INT_ARGB
        );
    }
}
