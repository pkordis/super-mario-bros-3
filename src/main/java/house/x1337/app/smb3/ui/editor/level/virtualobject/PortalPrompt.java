package house.x1337.app.smb3.ui.editor.level.virtualobject;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.model.game.Coordinates;

import java.awt.Component;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.SwingUtilities.getWindowAncestor;

/**
 * The dialogs a portal placement can raise, kept behind one bean so the placement logic in
 * {@code LevelSceneEditorTab} can be exercised without opening windows.
 */
@Singleton
public class PortalPrompt {
    /**
     * Opens the Place Pipe Portal (or Place Warp Portal) window and waits for it to close.
     *
     * @param types the types the author may choose from; a single one is shown fixed
     * @return what the author entered, or empty when they canceled
     */
    public Optional<PortalDetails> ask(
        final Component parent,
        final VirtualObjectType type,
        final Coordinates anchor,
        final List<PortalType> types
    ) {
        final PlacePortalWindow window = getBean(
            PlacePortalWindow.class,
            getWindowAncestor(parent),
            type,
            anchor,
            types
        );
        window.setVisible(true);
        return window.getResult();
    }

    /** Says why a portal of this kind cannot go where the author clicked. */
    public void warn(final Component parent, final VirtualObjectType type, final String reason) {
        showMessageDialog(parent, reason, "Cannot Place " + portalNoun(type), WARNING_MESSAGE);
    }

    public String portalNoun(final VirtualObjectType type) {
        if (type == DOOR) {
            return "Door Portal";
        }
        return type != null && type.isPipe() ? "Pipe Portal" : "Warp Portal";
    }
}
