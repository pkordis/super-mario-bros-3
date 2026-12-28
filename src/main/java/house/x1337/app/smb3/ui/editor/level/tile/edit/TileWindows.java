package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.service.TileAmbiguity;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.util.factory.NewTilesReviewWindowFactory.fromTiles;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Dialog.ModalityType.APPLICATION_MODAL;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.NONE;
import static java.lang.Math.max;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.INFORMATION_MESSAGE;
import static javax.swing.JOptionPane.OK_CANCEL_OPTION;
import static javax.swing.JOptionPane.OK_OPTION;
import static javax.swing.JOptionPane.PLAIN_MESSAGE;
import static javax.swing.JOptionPane.QUESTION_MESSAGE;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showConfirmDialog;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.SwingUtilities.getWindowAncestor;
import static javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE;

/**
 * The windows and dialogs of tile editing, kept behind one bean so the code that opens them can be exercised
 * without opening windows.
 */
@Singleton
public class TileWindows {
    public void openEditor(final Tile tile) {
        getBean(EditTileWindow.class, getBean(GameEditorWindow.class), tile).setVisible(true);
    }

    public void openReview(final List<Tile> tiles) {
        fromTiles(tiles).setVisible(true);
    }

    /** @return whether the author chose to go ahead */
    public boolean confirmLayerMove(
        final Component parent,
        final String message
    ) {
        return showConfirmDialog(parent, message, "Move Tile to Another Layer", OK_CANCEL_OPTION, WARNING_MESSAGE)
            == OK_OPTION;
    }

    /** @return whether the author chose to go ahead */
    public boolean confirmLevelObjectReplacement(
        final Component parent,
        final String message
    ) {
        return showConfirmDialog(
            parent,
            message,
            "Replace Level Object",
            OK_CANCEL_OPTION,
            WARNING_MESSAGE
        ) == OK_OPTION;
    }

    /** @return whether the author chose to go ahead */
    public boolean confirmReferenceUpdate(
        final Component parent,
        final String message
    ) {
        return showConfirmDialog(
            parent,
            message,
            "Update All References",
            OK_CANCEL_OPTION,
            INFORMATION_MESSAGE
        ) == OK_OPTION;
    }

    /** @return whether the author chose to go ahead */
    public boolean confirmTileReplacement(
        final Component parent,
        final String message
    ) {
        return showConfirmDialog(parent, message, "Replace Tile", OK_CANCEL_OPTION, WARNING_MESSAGE) == OK_OPTION;
    }

    /** @return whether the author chose to go ahead, shown both tiles side by side above the message */
    public boolean confirmReplaceWith(
        final Component parent,
        final String message,
        final Tile source,
        final Tile target
    ) {
        final JPanel tiles = new JPanel();
        tiles.add(new JLabel(source.toThumbnail()));
        tiles.add(Box.createHorizontalStrut(8));
        tiles.add(new JLabel("→"));
        tiles.add(Box.createHorizontalStrut(8));
        tiles.add(new JLabel(target.toThumbnail()));
        final JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(tiles, NORTH);
        content.add(new JLabel(message), SOUTH);
        return showConfirmDialog(parent, content, "Replace With", OK_CANCEL_OPTION, QUESTION_MESSAGE) == OK_OPTION;
    }

    /**
     * Runs {@code task} away from the event thread while a window that cannot be closed shows how many of the
     * {@code areas} level scenes and world maps it has updated, and returns once it is done.
     *
     * @param task given what to tell after each level scene or world map, the number done so far
     */
    public void showReferenceUpdate(
        final Component parent,
        final int areas,
        final Consumer<IntConsumer> task
    ) {
        final Window owner = parent == null || parent instanceof Window ? (Window) parent : getWindowAncestor(parent);
        final JDialog dialog = new JDialog(owner, "Updating References", APPLICATION_MODAL);
        final JProgressBar bar = new JProgressBar(0, max(areas, 1));
        bar.setStringPainted(true);
        bar.setString(progressText(0, areas));
        bar.setPreferredSize(new Dimension(360, 24));
        final JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(createEmptyBorder(12, 12, 12, 12));
        content.add(new JLabel("Replacing the tile in every level scene and world map..."), NORTH);
        content.add(bar, CENTER);
        dialog.setContentPane(content);
        dialog.setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);

        final SwingWorker<Void, Integer> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                task.accept(this::publish);
                return null;
            }

            @Override
            protected void process(final List<Integer> chunks) {
                final int done = chunks.getLast();
                bar.setValue(done);
                bar.setString(progressText(done, areas));
            }

            @Override
            protected void done() {
                dialog.dispose();
            }
        };
        worker.execute();
        // Modal: this returns once done() has closed the window
        dialog.setVisible(true);
        try {
            worker.get();
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The reference update was interrupted.", exception);
        } catch (final ExecutionException exception) {
            throw new IllegalStateException("The reference update failed.", exception.getCause());
        }
    }

    /** @return the type the author picked for a copy of {@code source}, empty when cancelled */
    public Optional<TileType> chooseTypeToCopyAs(
        final Component parent,
        final Tile source,
        final List<TileType> types
    ) {
        final JComboBox<String> typeCombo = new JComboBox<>(types.stream().map(TileType::getLabel)
            .toArray(String[]::new));
        final JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(new JLabel(source.toThumbnail()), BorderLayout.WEST);
        final JPanel fields = new JPanel(new BorderLayout(4, 4));
        fields.add(new JLabel("<html>A new tile with the pixels of tile #" + source.getId() + " ("
            + source.getType().getLabel() + "), of type:</html>"), NORTH);
        fields.add(typeCombo, CENTER);
        content.add(fields, CENTER);
        final boolean confirmed = showConfirmDialog(
            parent,
            content,
            "Copy as New Type",
            OK_CANCEL_OPTION,
            PLAIN_MESSAGE
        ) == OK_OPTION;
        return confirmed ? Optional.of(types.get(typeCombo.getSelectedIndex())) : Optional.empty();
    }

    public void sayNoTypeToCopyAs(
        final Component parent,
        final Tile source
    ) {
        showMessageDialog(
            parent,
            "Every type tile #" + source.getId() + " could be copied as is already held by a tile with its pixels.",
            "Copy as New Type",
            INFORMATION_MESSAGE
        );
    }

    /**
     * Asks which tile each ambiguous pattern of an import is, in one window: a row per pattern, its pixels and a
     * dropdown of its candidates, labelled by {@code labels}.
     *
     * @return the tile picked for each ambiguity, empty when the author cancelled
     */
    public Optional<Map<TileAmbiguity, Tile>> chooseImportedTiles(
        final Component parent,
        final List<TileAmbiguity> ambiguities,
        final Function<Tile, String> labels
    ) {
        final JPanel rows = new JPanel(new GridBagLayout());
        final GridBagConstraints cell = new GridBagConstraints();
        cell.insets = new Insets(4, 4, 4, 8);
        cell.anchor = GridBagConstraints.WEST;
        cell.gridy = 0;
        final Map<TileAmbiguity, JComboBox<String>> combos = new LinkedHashMap<>();
        for (final TileAmbiguity ambiguity : ambiguities) {
            final JComboBox<String> combo = new JComboBox<>(ambiguity.candidates().stream().map(labels)
                .toArray(String[]::new));
            combos.put(ambiguity, combo);
            cell.gridx = 0;
            rows.add(new JLabel(ambiguity.candidates().getFirst().toThumbnail()), cell);
            cell.gridx = 1;
            rows.add(new JLabel(ambiguity.cells().size() + " cell(s)"), cell);
            cell.gridx = 2;
            cell.fill = HORIZONTAL;
            cell.weightx = 1;
            rows.add(combo, cell);
            cell.fill = NONE;
            cell.weightx = 0;
            cell.gridy++;
        }
        final JScrollPane scroll = new JScrollPane(rows);
        scroll.setPreferredSize(new Dimension(560, Math.clamp(ambiguities.size() * 44L + 8, 60, 420)));
        final JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(new JLabel("<html>These pixels are more than one tile. Pick the one each is in this "
            + "import:</html>"), NORTH);
        content.add(scroll, CENTER);
        if (showConfirmDialog(parent, content, "Ambiguous Tiles", OK_CANCEL_OPTION, PLAIN_MESSAGE) != OK_OPTION) {
            return Optional.empty();
        }
        final Map<TileAmbiguity, Tile> choices = new LinkedHashMap<>();
        combos.forEach((ambiguity, combo) -> choices.put(
            ambiguity,
            ambiguity.candidates().get(combo.getSelectedIndex())
        ));
        return Optional.of(choices);
    }

    /** Tells where the stamp made from {@code tile} took its place, in {@code cells} cells of the saved areas. */
    public void sayReplacedByItsStamp(final Tile tile, final int cells) {
        showMessageDialog(
            getBean(GameEditorWindow.class),
            "Tile #" + tile.getId() + " is now this stamp: it is out of the palette, and later imports place the "
                + "stamp wherever it appears.\nIt was replaced in " + cells + " cell(s) of the saved "
                + (tile.getContext() == WORLD_MAP ? "world maps" : "level scenes") + ", and in the open tabs.",
            "Tile Replaced by Its Stamp",
            INFORMATION_MESSAGE
        );
    }

    public void sayNoUnresolvedTiles(final Component parent) {
        showMessageDialog(parent, "Every tile has a type.", "No Unresolved Tiles", INFORMATION_MESSAGE);
    }

    String progressText(
        final int done,
        final int areas
    ) {
        return done + " of " + areas + " level scenes and world maps updated";
    }
}
