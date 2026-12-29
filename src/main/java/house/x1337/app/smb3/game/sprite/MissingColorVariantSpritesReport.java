package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.annotation.Singleton;

import java.util.Optional;

import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.SwingUtilities.invokeLater;

/** Tells the author, in a modal error dialog, that a run stopped on an object whose color variant has no sprites. */
@Singleton
public class MissingColorVariantSpritesReport {
    static final String TITLE = "Missing Color Variant Sprites";

    /** @return the missing sprites behind {@code error}, anywhere in its causes */
    public Optional<MissingColorVariantSpritesException> findIn(final Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof final MissingColorVariantSpritesException missing) {
                return Optional.of(missing);
            }
        }
        return Optional.empty();
    }

    /** Shows the dialog on the event thread. */
    public void show(final MissingColorVariantSpritesException missing) {
        invokeLater(() -> showMessageDialog(null, missing.dialogMessage(), TITLE, ERROR_MESSAGE));
    }
}
