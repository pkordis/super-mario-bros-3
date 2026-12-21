package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.Cursor.CROSSHAIR_CURSOR;
import static java.awt.Cursor.getPredefinedCursor;

/**
 * The tile's 16 x 16 pixels, scaled up. With the eraser a click clears the pixel and every touching pixel of its
 * color; with a brush color it paints that one pixel.
 */
final class TilePixelGrid extends JPanel {
    private static final int PIXEL_SCALE = 10;
    private static final int PANEL_SIZE = TILE_SPRITE_SIZE * PIXEL_SCALE;
    private static final Color CHECKER_LIGHT = new Color(204, 204, 204);
    private static final Color CHECKER_DARK = new Color(153, 153, 153);
    private static final Color GRID_COLOR = new Color(0, 0, 0, 60);
    private static final List<Coordinates> NEIGHBOUR_DIRECTIONS = List.of(
        of(0, -1),
        of(0, 1),
        of(-1, 0),
        of(1, 0)
    );

    private int[] workingPixels;
    private Color brush;

    TilePixelGrid() {
        final Dimension panelSize = new Dimension(PANEL_SIZE, PANEL_SIZE);
        setPreferredSize(panelSize);
        setMinimumSize(panelSize);
        setMaximumSize(panelSize);
        setCursor(getPredefinedCursor(CROSSHAIR_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(final MouseEvent e) {
                paintAt(of(e.getX() / PIXEL_SCALE, e.getY() / PIXEL_SCALE));
            }
        });
    }

    void loadTile(final Tile tile) {
        final int[] pixels = tile == null ? null : tile.getDisplayArgbData();
        if (pixels == null) {
            workingPixels = null;
        } else {
            workingPixels = pixels.clone();
        }
        repaint();
    }

    int[] getWorkingPixels() {
        return workingPixels == null ? null : workingPixels.clone();
    }

    void useEraser() {
        brush = null;
    }

    void useColour(final Color colour) {
        brush = colour;
    }

    void paintAt(final Coordinates pixel) {
        if (workingPixels == null || isOutsideTheTile(pixel)) {
            return;
        }
        if (brush != null) {
            workingPixels[indexOf(pixel)] = brush.getRGB() | 0xFF000000;
            repaint();
            return;
        }
        final int clickedArgb = workingPixels[indexOf(pixel)];
        if ((clickedArgb >>> 24) == 0) {
            return;
        }
        floodFillTransparent(pixel, clickedArgb);
        repaint();
    }

    private void floodFillTransparent(final Coordinates start, final int targetArgb) {
        final Deque<Coordinates> queue = new ArrayDeque<>();
        queue.add(start);
        workingPixels[indexOf(start)] = 0x00000000;

        while (!queue.isEmpty()) {
            final Coordinates position = queue.poll();

            for (final Coordinates direction : NEIGHBOUR_DIRECTIONS) {
                final Coordinates neighbour = of(
                    position.x() + direction.x(),
                    position.y() + direction.y()
                );
                if (isOutsideTheTile(neighbour)) {
                    continue;
                }
                final int index = indexOf(neighbour);
                if (workingPixels[index] == targetArgb) {
                    workingPixels[index] = 0x00000000;
                    queue.add(neighbour);
                }
            }
        }
    }

    private static boolean isOutsideTheTile(final Coordinates pixel) {
        return pixel.x() < 0 || pixel.x() >= TILE_SPRITE_SIZE || pixel.y() < 0 || pixel.y() >= TILE_SPRITE_SIZE;
    }

    private static int indexOf(final Coordinates pixel) {
        return pixel.y() * TILE_SPRITE_SIZE + pixel.x();
    }

    @Override
    protected void paintComponent(final Graphics graphics) {
        super.paintComponent(graphics);
        final Graphics2D graphics2D = (Graphics2D) graphics.create();
        try {
            for (int row = 0; row < TILE_SPRITE_SIZE; row++) {
                for (int col = 0; col < TILE_SPRITE_SIZE; col++) {
                    final int px = col * PIXEL_SCALE;
                    final int py = row * PIXEL_SCALE;
                    if (workingPixels == null) {
                        drawTransparentCell(graphics2D, px, py);
                    } else {
                        final int argb = workingPixels[row * TILE_SPRITE_SIZE + col];
                        if ((argb >>> 24) == 0) {
                            drawTransparentCell(graphics2D, px, py);
                        } else {
                            graphics2D.setColor(new Color(argb, true));
                            graphics2D.fillRect(px, py, PIXEL_SCALE, PIXEL_SCALE);
                        }
                    }
                }
            }
            graphics2D.setColor(GRID_COLOR);
            for (int i = 0; i <= TILE_SPRITE_SIZE; i++) {
                graphics2D.drawLine(i * PIXEL_SCALE, 0, i * PIXEL_SCALE, PANEL_SIZE);
                graphics2D.drawLine(0, i * PIXEL_SCALE, PANEL_SIZE, i * PIXEL_SCALE);
            }
        } finally {
            graphics2D.dispose();
        }
    }

    private static void drawTransparentCell(
        final Graphics2D graphics2D,
        final int px,
        final int py
    ) {
        final int half = PIXEL_SCALE / 2;
        graphics2D.setColor(CHECKER_LIGHT);
        graphics2D.fillRect(px, py, half, half);
        graphics2D.setColor(CHECKER_DARK);
        graphics2D.fillRect(px + half, py, half, half);
        graphics2D.setColor(CHECKER_DARK);
        graphics2D.fillRect(px, py + half, half, half);
        graphics2D.setColor(CHECKER_LIGHT);
        graphics2D.fillRect(px + half, py + half, half, half);
    }
}

