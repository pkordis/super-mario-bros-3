package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import lombok.Getter;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.function.Consumer;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createLineBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static javax.swing.SwingUtilities.getWindowAncestor;

/**
 * Mesen's palette in small swatches, the color picked so far and a More colours... button that opens
 * {@link MoreColoursWindow} for the palette at a larger size or a color typed in hex.
 */
public final class TileColourPickerPanel extends JPanel {
    private static final int SWATCH_SIZE = 12;

    private final HexColourParser parser = new HexColourParser();
    private final PaletteSwatchGrid swatches = new PaletteSwatchGrid(SWATCH_SIZE);
    private final JPanel selectedSwatch = new JPanel();
    private final JLabel selectedLabel = new JLabel("No colour");
    private Consumer<Color> onColour = colour -> { };
    @Getter
    private Color selected;

    public TileColourPickerPanel() {
        setLayout(new BorderLayout(4, 4));
        setBorder(createTitledBorder(createEtchedBorder(), "Colour Picker"));
        swatches.onPick(this::pick);

        final JButton moreButton = new JButton("More colours...");
        moreButton.addActionListener(event -> openMoreColours());
        selectedSwatch.setPreferredSize(new Dimension(SWATCH_SIZE * 2, SWATCH_SIZE * 2));
        selectedSwatch.setBorder(createLineBorder(Color.DARK_GRAY));
        selectedSwatch.setOpaque(false);

        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        footer.add(selectedSwatch);
        footer.add(selectedLabel);
        footer.add(moreButton);
        add(swatches, CENTER);
        add(footer, SOUTH);
    }

    public void onColour(final Consumer<Color> listener) {
        onColour = listener;
    }

    /** Picks the colour, as a click on its swatch or a selection in the More Colours window does. */
    public void pick(final Color colour) {
        show(colour);
        onColour.accept(colour);
    }

    /** Shows no colour picked, without telling the listener. */
    public void clearSelection() {
        show(null);
    }

    private void show(final Color colour) {
        selected = colour;
        swatches.select(colour);
        selectedSwatch.setOpaque(colour != null);
        if (colour != null) {
            selectedSwatch.setBackground(colour);
        }
        selectedLabel.setText(colour == null ? "No colour" : parser.format(colour));
        selectedSwatch.repaint();
    }

    private void openMoreColours() {
        final MoreColoursWindow window = new MoreColoursWindow(getWindowAncestor(this), selected);
        window.setVisible(true);
        window.getResult().ifPresent(this::pick);
    }
}
