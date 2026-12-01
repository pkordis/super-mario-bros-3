package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;

import javax.swing.JPanel;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.RenderingHints.KEY_INTERPOLATION;
import static java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
import static java.lang.Math.clamp;
import static javax.swing.SwingUtilities.isLeftMouseButton;
import static javax.swing.SwingUtilities.isRightMouseButton;

/**
 * Draws a world map tab's visible layers, bottom to top, with grid lines and the armed tile at half opacity under
 * the pointer. A left press or drag paints, a right one erases. Only the cells inside the clip are drawn.
 */
public class WorldMapEditorGrid extends JPanel {
    private static final Color GRID_LINES = new Color(0, 0, 0, 40);
    private static final float PREVIEW_ALPHA = 0.5f;

    private final WorldMapEditorTab tab;
    private final Map<Integer, BufferedImage> tileImageCache = new HashMap<>();
    private Coordinates hoveredCell;

    public WorldMapEditorGrid(final WorldMapEditorTab tab) {
        this.tab = tab;
        setBackground(Color.WHITE);
        final MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(final MouseEvent event) {
                hover(cellUnder(event));
                edit(event);
            }

            @Override
            public void mouseDragged(final MouseEvent event) {
                hover(cellUnder(event));
                edit(event);
            }

            @Override
            public void mouseMoved(final MouseEvent event) {
                hover(cellUnder(event));
            }

            @Override
            public void mouseExited(final MouseEvent event) {
                hover(null);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** Drops the cached image of a tile whose pixels changed, so the next paint draws it again. */
    public void invalidateTile(final int tileId) {
        tileImageCache.remove(tileId);
        repaint();
    }

    public void repaintCell(final Coordinates cell) {
        repaint(cellBox(cell));
    }

    /** Repaints the cell under the pointer, after the armed tile or the active layer changed. */
    public void refreshPreview() {
        if (hoveredCell != null) {
            repaintCell(hoveredCell);
        }
    }

    private void edit(final MouseEvent event) {
        final Coordinates cell = cellUnder(event);
        if (isRightMouseButton(event)) {
            tab.eraseAt(cell);
        } else if (isLeftMouseButton(event)) {
            tab.paintAt(cell);
        }
    }

    private void hover(final Coordinates cell) {
        tab.updateStatus(cell);
        if (Objects.equals(cell, hoveredCell)) {
            return;
        }
        final Coordinates previous = hoveredCell;
        hoveredCell = cell;
        if (previous != null) {
            repaintCell(previous);
        }
        refreshPreview();
    }

    private Coordinates cellUnder(final MouseEvent event) {
        return of(event.getX() / TILE_SIZE, event.getY() / TILE_SIZE);
    }

    private Rectangle cellBox(final Coordinates cell) {
        return new Rectangle(cell.x() * TILE_SIZE, cell.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
    }

    @Override
    protected void paintComponent(final Graphics g) {
        super.paintComponent(g);
        final Graphics2D graphics = (Graphics2D) g.create();
        graphics.setRenderingHint(KEY_INTERPOLATION, VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        final Rectangle clip = graphics.getClipBounds() != null
            ? graphics.getClipBounds()
            : new Rectangle(0, 0, getWidth(), getHeight());
        final int lastColumn = tab.getDimensions().columns() - 1;
        final int lastRow = tab.getDimensions().rows() - 1;
        final int firstVisibleColumn = clamp(clip.x / TILE_SIZE, 0, lastColumn);
        final int lastVisibleColumn = clamp((clip.x + clip.width - 1) / TILE_SIZE, 0, lastColumn);
        final int firstVisibleRow = clamp(clip.y / TILE_SIZE, 0, lastRow);
        final int lastVisibleRow = clamp((clip.y + clip.height - 1) / TILE_SIZE, 0, lastRow);

        for (final WorldMapLayer layer : tab.getLayersBottomToTop()) {
            if (!layer.isVisible()) {
                continue;
            }
            for (int row = firstVisibleRow; row <= lastVisibleRow; row++) {
                for (int column = firstVisibleColumn; column <= lastVisibleColumn; column++) {
                    drawTile(graphics, layer.getTiles()[row][column], column, row);
                }
            }
        }

        graphics.setColor(GRID_LINES);
        graphics.setStroke(new BasicStroke(1f));
        for (int column = firstVisibleColumn; column <= lastVisibleColumn + 1; column++) {
            graphics.drawLine(
                column * TILE_SIZE,
                firstVisibleRow * TILE_SIZE,
                column * TILE_SIZE,
                (lastVisibleRow + 1) * TILE_SIZE
            );
        }
        for (int row = firstVisibleRow; row <= lastVisibleRow + 1; row++) {
            graphics.drawLine(
                firstVisibleColumn * TILE_SIZE,
                row * TILE_SIZE,
                (lastVisibleColumn + 1) * TILE_SIZE,
                row * TILE_SIZE
            );
        }

        if (hoveredCell != null && !tab.isOutsideTheMap(hoveredCell) && tab.canPaintSelectedTile()) {
            final Composite opaque = graphics.getComposite();
            graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, PREVIEW_ALPHA));
            drawTile(graphics, tab.getPaletteSelectionService().getSelectedTile(), hoveredCell.x(), hoveredCell.y());
            graphics.setComposite(opaque);
        }
        graphics.dispose();
    }

    private void drawTile(final Graphics2D graphics, final Tile tile, final int column, final int row) {
        if (tile == null || tile == NULL_TILE || tile.getDisplayArgbData() == null) {
            return;
        }
        final BufferedImage image = tileImageCache.computeIfAbsent(tile.getId(), id -> tile.toImage());
        graphics.drawImage(image, column * TILE_SIZE, row * TILE_SIZE, TILE_SIZE, TILE_SIZE, null);
    }
}
