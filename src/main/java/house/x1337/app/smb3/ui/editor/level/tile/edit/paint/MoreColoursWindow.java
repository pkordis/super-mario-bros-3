package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.Optional;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createLineBorder;
import static javax.swing.BorderFactory.createTitledBorder;

/**
 * Every color of Mesen's palette at a larger size, and a hex box for any other color, with a preview of the color
 * the box or the last swatch clicked gives. Select closes the window with that color; Cancel with none.
 */
public final class MoreColoursWindow extends JDialog {
    private static final int SWATCH_SIZE = 22;

    private final HexColourParser parser = new HexColourParser();
    private final PaletteSwatchGrid swatches = new PaletteSwatchGrid(SWATCH_SIZE);
    private final JTextField hexField = new JTextField(8);
    private final JPanel preview = new JPanel();
    private final JButton selectButton = new JButton("Select");
    private Color result;

    public MoreColoursWindow(final Window owner, final Color current) {
        super(owner, "More Colours", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        swatches.select(current);
        swatches.onPick(colour -> hexField.setText(parser.format(colour)));
        final JPanel palettePanel = new JPanel(new BorderLayout());
        palettePanel.setBorder(createTitledBorder(createEtchedBorder(), "Palette"));
        palettePanel.add(swatches, CENTER);

        preview.setPreferredSize(new Dimension(SWATCH_SIZE * 2, SWATCH_SIZE));
        preview.setBorder(createLineBorder(Color.DARK_GRAY));
        hexField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(final DocumentEvent event) {
                showTypedColour();
            }

            @Override
            public void removeUpdate(final DocumentEvent event) {
                showTypedColour();
            }

            @Override
            public void changedUpdate(final DocumentEvent event) {
                showTypedColour();
            }
        });
        final JPanel customRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        customRow.setBorder(createTitledBorder(createEtchedBorder(), "Custom colour"));
        customRow.add(new JLabel("Hex:"));
        customRow.add(hexField);
        customRow.add(preview);

        selectButton.addActionListener(event -> {
            result = parser.parse(hexField.getText()).orElse(null);
            dispose();
        });
        final JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());
        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(selectButton);
        footer.add(cancelButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(10, 10, 10, 10));
        root.add(palettePanel, NORTH);
        root.add(customRow, CENTER);
        root.add(footer, SOUTH);
        setContentPane(root);

        hexField.setText(current == null ? "" : parser.format(current));
        showTypedColour();
        getRootPane().setDefaultButton(selectButton);
        pack();
        setLocationRelativeTo(owner);
    }

    /** @return the colour selected, or empty when the window was cancelled or closed */
    public Optional<Color> getResult() {
        return Optional.ofNullable(result);
    }

    private void showTypedColour() {
        final Optional<Color> colour = parser.parse(hexField.getText());
        preview.setOpaque(colour.isPresent());
        colour.ifPresent(preview::setBackground);
        swatches.select(colour.orElse(null));
        selectButton.setEnabled(colour.isPresent());
        preview.repaint();
    }
}
