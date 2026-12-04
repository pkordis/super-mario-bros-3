package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.Coordinates;

import java.awt.Component;
import java.util.List;
import java.util.Optional;

import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/** Lets a world map be saved or run only when it holds exactly one Start tile, and shows an error otherwise. */
@Singleton
public class WorldMapStartTileCheck {
    public boolean passes(final Component parent, final WorldMapEditorTab tab) {
        final Optional<String> problem = describeProblem(tab.findStartTileCells());
        problem.ifPresent(message -> showMessageDialog(parent, message, "Start Tile Required", ERROR_MESSAGE));
        return problem.isEmpty();
    }

    Optional<String> describeProblem(final List<Coordinates> startCells) {
        if (startCells.size() == 1) {
            return Optional.empty();
        }
        final StringBuilder message = new StringBuilder();
        if (startCells.isEmpty()) {
            message.append("The map has no Start tile.\n");
        } else {
            message.append("The map has ").append(startCells.size()).append(" Start tiles:\n");
            for (final Coordinates cell : startCells) {
                message.append("  col=").append(cell.x()).append("  row=").append(cell.y()).append('\n');
            }
        }
        message.append("A map needs exactly one Start tile to be saved or run.");
        return Optional.of(message.toString());
    }
}
