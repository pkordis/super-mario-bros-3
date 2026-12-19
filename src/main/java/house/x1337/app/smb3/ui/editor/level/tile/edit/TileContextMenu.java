package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.ui.tile.Tile;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import static javax.swing.SwingUtilities.invokeLater;

/** A Tiles palette tile's right-click menu: Edit, and Replace With.... */
@Singleton
@RequiredArgsConstructor
public class TileContextMenu {
    private final TileWindows tileWindows;
    private final TileReplacementPicker tileReplacementPicker;

    public JPopupMenu forTile(final Tile tile) {
        final JMenuItem edit = new JMenuItem("Edit");
        edit.addActionListener(event -> tileWindows.openEditor(tile));
        final JMenuItem replaceWith = new JMenuItem("Replace With...");
        replaceWith.addActionListener(event -> tileReplacementPicker.arm(tile));
        final JPopupMenu menu = new JPopupMenu();
        menu.add(edit);
        menu.add(replaceWith);
        menu.addPopupMenuListener(new GivingUpListener(menu));
        return menu;
    }

    /** A right click while Replace With... waits for its tile only gives up: the menu does not show. */
    private final class GivingUpListener implements PopupMenuListener {
        private final JPopupMenu menu;

        private GivingUpListener(final JPopupMenu menu) {
            this.menu = menu;
        }

        @Override
        public void popupMenuWillBecomeVisible(final PopupMenuEvent event) {
            if (tileReplacementPicker.isArmed()) {
                tileReplacementPicker.cancel();
                invokeLater(() -> menu.setVisible(false));
            }
        }

        @Override
        public void popupMenuWillBecomeInvisible(final PopupMenuEvent event) {
            // Nothing to do
        }

        @Override
        public void popupMenuCanceled(final PopupMenuEvent event) {
            // Nothing to do
        }
    }
}
