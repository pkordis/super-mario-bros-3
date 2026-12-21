package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.MesenPalette.COLUMNS;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.MesenPalette.ROWS;
import static java.awt.Color.RED;
import static java.awt.Cursor.HAND_CURSOR;
import static java.awt.Cursor.getPredefinedCursor;

/** Mesen's palette as a grid of square swatches; a click picks the color under it, and the picked one is framed. */
public final class PaletteSwatchGrid extends JComponent {
    private static final Color FRAME = RED;
    private static final Color GAP = new Color(96, 96, 96);

    private final MesenPalette palette = new MesenPalette();
    private final int swatchSize;
    private Consumer<Color> onPick = colour -> { };
    private Color selected;

    public PaletteSwatchGrid(final int swatchSize) {
        this.swatchSize = swatchSize;
        final Dimension size = new Dimension(COLUMNS * swatchSize + 1, ROWS * swatchSize + 1);
        setPreferredSize(size);
        setMinimumSize(size);
        setCursor(getPredefinedCursor(HAND_CURSOR));
        setToolTipText("");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(final MouseEvent event) {
                colourUnder(event.getX(), event.getY()).ifPresent(colour -> {
                    select(colour);
                    onPick.accept(colour);
                });
            }
        });
    }

    public void onPick(final Consumer<Color> listener) {
        onPick = listener;
    }

    /** Frames the colour's swatch, or none for {@code null} or a colour that is not in the palette. */
    public void select(final Color colour) {
        selected = colour;
        repaint();
    }

    @Override
    public String getToolTipText(final MouseEvent event) {
        return colourUnder(event.getX(), event.getY())
            .map(colour -> new HexColourParser().format(colour))
            .orElse(null);
    }

    private Optional<Color> colourUnder(final int x, final int y) {
        final int column = x / swatchSize;
        final int row = y / swatchSize;
        if (x < 0 || y < 0 || column >= COLUMNS || row >= ROWS) {
            return Optional.empty();
        }
        return palette.colourAt(row, column);
    }

    @Override
    protected void paintComponent(final Graphics graphics) {
        super.paintComponent(graphics);
        graphics.setColor(GAP);
        graphics.fillRect(0, 0, COLUMNS * swatchSize + 1, ROWS * swatchSize + 1);
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                final int x = column * swatchSize;
                final int y = row * swatchSize;
                final Optional<Color> colour = palette.colourAt(row, column);
                if (colour.isEmpty()) {
                    continue;
                }
                graphics.setColor(colour.get());
                graphics.fillRect(x + 1, y + 1, swatchSize - 1, swatchSize - 1);
                if (Objects.equals(colour.get(), selected)) {
                    graphics.setColor(FRAME);
                    graphics.drawRect(x, y, swatchSize, swatchSize);
                    graphics.drawRect(x + 1, y + 1, swatchSize - 2, swatchSize - 2);
                }
            }
        }
    }
}
