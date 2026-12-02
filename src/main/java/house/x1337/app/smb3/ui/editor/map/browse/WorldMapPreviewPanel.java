package house.x1337.app.smb3.ui.editor.map.browse;

import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.browse.BrowsePreviewPanel;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.awt.Color.GRAY;
import static java.awt.Font.ITALIC;
import static java.awt.Font.SANS_SERIF;
import static java.awt.RenderingHints.KEY_INTERPOLATION;
import static java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static java.lang.Math.clamp;
import static java.lang.Math.min;

/**
 * The whole selected map, every layer bottom to top, with tiles shrunk as far as needed to fit the panel.
 */
public class WorldMapPreviewPanel extends BrowsePreviewPanel<WorldMap> {
    private static final String SELECT_MAP = "Select a map to preview";

    private final Map<Integer, BufferedImage> tileImageCache = new HashMap<>();
    private WorldMap worldMap;
    private BufferedImage composite;
    private int compositeTilePixels;

    @Override
    public void renderPreview(final WorldMap worldMap) {
        this.worldMap = worldMap;
        composite = null;
        repaint();
    }

    @Override
    protected void paintComponent(final Graphics graphics) {
        super.paintComponent(graphics);
        final Graphics2D graphics2D = (Graphics2D) graphics.create();
        try {
            if (worldMap == null) {
                drawPlaceholder(graphics2D);
            } else {
                graphics2D.drawImage(compositeFor(tilePixels()), 0, 0, null);
            }
        } finally {
            graphics2D.dispose();
        }
    }

    int tilePixels() {
        final int fitsWidth = getWidth() / worldMap.getDimensions().columns();
        final int fitsHeight = getHeight() / worldMap.getDimensions().rows();
        return clamp(min(fitsWidth, fitsHeight), 1, TILE_SPRITE_SIZE);
    }

    private BufferedImage compositeFor(final int tilePixels) {
        if (composite != null && compositeTilePixels == tilePixels) {
            return composite;
        }
        final int columns = worldMap.getDimensions().columns();
        final int rows = worldMap.getDimensions().rows();
        final BufferedImage image = new BufferedImage(columns * tilePixels, rows * tilePixels, TYPE_INT_ARGB);
        final Graphics2D imageGraphics = image.createGraphics();
        imageGraphics.setRenderingHint(KEY_INTERPOLATION, VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        try {
            worldMap.getLayers().values().stream()
                .sorted(Comparator.comparingInt(layer -> layer.getType().getOrder()))
                .forEach(layer -> drawLayer(imageGraphics, layer, tilePixels));
        } finally {
            imageGraphics.dispose();
        }
        composite = image;
        compositeTilePixels = tilePixels;
        return image;
    }

    private void drawLayer(final Graphics2D graphics, final WorldMapLayer layer, final int tilePixels) {
        final Tile[][] tiles = layer.getTiles();
        for (int row = 0; row < tiles.length; row++) {
            for (int column = 0; column < tiles[row].length; column++) {
                final Tile tile = tiles[row][column];
                if (tile == null || tile == NULL_TILE || tile.getDisplayArgbData() == null) {
                    continue;
                }
                final BufferedImage tileImage = tileImageCache.computeIfAbsent(tile.getId(), id -> tile.toImage());
                graphics.drawImage(
                    tileImage,
                    column * tilePixels,
                    row * tilePixels,
                    tilePixels,
                    tilePixels,
                    null
                );
            }
        }
    }

    private void drawPlaceholder(final Graphics2D graphics) {
        graphics.setColor(GRAY);
        graphics.setFont(new Font(SANS_SERIF, ITALIC, 11));
        final int stringWidth = graphics.getFontMetrics().stringWidth(SELECT_MAP);
        graphics.drawString(SELECT_MAP, (getWidth() - stringWidth) / 2, getHeight() / 2);
    }
}
