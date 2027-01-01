package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool;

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
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.COLOR_ERASER;
import static java.awt.Cursor.CROSSHAIR_CURSOR;
import static java.awt.Cursor.getPredefinedCursor;

/**
 * A tile's 16 x 16 pixels, or a whole stamp's, scaled up. A click does what the tool in use does ({@link PixelTool}):
 * the eraser clears the pixel and every touching pixel of its color, the filler paints them in the brush color, the
 * drawer paints that one pixel. The filler and the drawer do nothing until a brush color is picked. A stamp's tile
 * edges are drawn darker.
 */
final class TilePixelGrid extends JPanel {
    private static final int PIXEL_SCALE = 10;
    private static final Color CHECKER_LIGHT = new Color(204, 204, 204);
    private static final Color CHECKER_DARK = new Color(153, 153, 153);
    private static final Color GRID_COLOR = new Color(0, 0, 0, 60);
    private static final Color TILE_EDGE_COLOR = new Color(0, 0, 0, 160);
    private static final int TRANSPARENT = 0;
    private static final List<Coordinates> NEIGHBOUR_DIRECTIONS = List.of(
        of(0, -1),
        of(0, 1),
        of(-1, 0),
        of(1, 0)
    );

    private int width = TILE_SPRITE_SIZE;
    private int height = TILE_SPRITE_SIZE;
    private int[] workingPixels;
    private PixelTool tool = COLOR_ERASER;
    private Color brush;

    TilePixelGrid() {
        sizeTo(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE);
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
        loadPixels(pixels, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE);
    }

    /** Shows {@code pixels}, {@code width} by {@code height} of them, row by row; {@code null} shows none. */
    void loadPixels(
        final int[] pixels,
        final int width,
        final int height
    ) {
        sizeTo(width, height);
        workingPixels = pixels == null ? null : pixels.clone();
        revalidate();
        repaint();
    }

    int[] getWorkingPixels() {
        return workingPixels == null ? null : workingPixels.clone();
    }

    void useTool(final PixelTool newTool) {
        tool = newTool;
    }

    void useColour(final Color colour) {
        brush = colour;
    }

    void paintAt(final Coordinates pixel) {
        if (workingPixels == null || isOutside(pixel)) {
            return;
        }
        final int clickedArgb = workingPixels[indexOf(pixel)];
        switch (tool) {
            case COLOR_ERASER -> {
                if ((clickedArgb >>> 24) != 0) {
                    floodFill(pixel, clickedArgb, TRANSPARENT);
                }
            }
            case COLOR_FILLER -> {
                if (brush != null && clickedArgb != opaque(brush)) {
                    floodFill(pixel, clickedArgb, opaque(brush));
                }
            }
            case PIXEL_DRAWER -> {
                if (brush != null) {
                    workingPixels[indexOf(pixel)] = opaque(brush);
                }
            }
        }
        repaint();
    }

    private int opaque(final Color colour) {
        return colour.getRGB() | 0xFF000000;
    }

    private void sizeTo(
        final int newWidth,
        final int newHeight
    ) {
        width = newWidth;
        height = newHeight;
        final Dimension panelSize = new Dimension(width * PIXEL_SCALE, height * PIXEL_SCALE);
        setPreferredSize(panelSize);
        setMinimumSize(panelSize);
        setMaximumSize(panelSize);
    }

    private void floodFill(
        final Coordinates start,
        final int targetArgb,
        final int replacementArgb
    ) {
        final Deque<Coordinates> queue = new ArrayDeque<>();
        queue.add(start);
        workingPixels[indexOf(start)] = replacementArgb;

        while (!queue.isEmpty()) {
            final Coordinates position = queue.poll();

            for (final Coordinates direction : NEIGHBOUR_DIRECTIONS) {
                final Coordinates neighbour = of(
                    position.x() + direction.x(),
                    position.y() + direction.y()
                );
                if (isOutside(neighbour)) {
                    continue;
                }
                final int index = indexOf(neighbour);
                if (workingPixels[index] == targetArgb) {
                    workingPixels[index] = replacementArgb;
                    queue.add(neighbour);
                }
            }
        }
    }

    private boolean isOutside(final Coordinates pixel) {
        return pixel.x() < 0 || pixel.x() >= width || pixel.y() < 0 || pixel.y() >= height;
    }

    private int indexOf(final Coordinates pixel) {
        return pixel.y() * width + pixel.x();
    }

    @Override
    protected void paintComponent(final Graphics graphics) {
        super.paintComponent(graphics);
        final Graphics2D graphics2D = (Graphics2D) graphics.create();
        try {
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    final int px = col * PIXEL_SCALE;
                    final int py = row * PIXEL_SCALE;
                    final int argb = workingPixels == null ? 0 : workingPixels[row * width + col];
                    // The checkerboard goes under every pixel so a semi-transparent one shows it through.
                    drawTransparentCell(graphics2D, px, py);
                    if ((argb >>> 24) != 0) {
                        graphics2D.setColor(new Color(argb, true));
                        graphics2D.fillRect(px, py, PIXEL_SCALE, PIXEL_SCALE);
                    }
                }
            }
            drawLines(graphics2D);
        } finally {
            graphics2D.dispose();
        }
    }

    private void drawLines(final Graphics2D graphics2D) {
        final int panelWidth = width * PIXEL_SCALE;
        final int panelHeight = height * PIXEL_SCALE;
        final boolean stamp = width > TILE_SPRITE_SIZE || height > TILE_SPRITE_SIZE;
        for (int column = 0; column <= width; column++) {
            graphics2D.setColor(stamp && column % TILE_SPRITE_SIZE == 0 ? TILE_EDGE_COLOR : GRID_COLOR);
            graphics2D.drawLine(column * PIXEL_SCALE, 0, column * PIXEL_SCALE, panelHeight);
        }
        for (int row = 0; row <= height; row++) {
            graphics2D.setColor(stamp && row % TILE_SPRITE_SIZE == 0 ? TILE_EDGE_COLOR : GRID_COLOR);
            graphics2D.drawLine(0, row * PIXEL_SCALE, panelWidth, row * PIXEL_SCALE);
        }
    }

    private void drawTransparentCell(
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
