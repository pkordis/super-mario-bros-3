package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.LevelObjectSource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindows;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.util.Optional;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static javax.swing.JOptionPane.INFORMATION_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.SwingUtilities.invokeLater;

/**
 * A Tiles palette tile's right-click menu: Edit, Replace With..., Copy as New Type..., making an enemy or an object (a
 * level scene tile) or an NPC (a world map tile) out of it, and Create Variant... for a single-tiled level object.
 */
@Singleton
@RequiredArgsConstructor
public class TileContextMenu {
    static final String CREATE_VARIANT = "Create Variant...";

    private final TileWindows tileWindows;
    private final TileReplacementPicker tileReplacementPicker;
    private final TileStampCreation tileStampCreation;

    public JPopupMenu forTile(final Tile tile) {
        final JMenuItem edit = new JMenuItem("Edit");
        edit.addActionListener(event -> tileWindows.openEditor(tile));
        final JMenuItem replaceWith = new JMenuItem("Replace With...");
        replaceWith.addActionListener(event -> tileReplacementPicker.arm(tile));
        final JPopupMenu menu = new JPopupMenu();
        menu.add(edit);
        menu.add(replaceWith);
        // Looked up on use: the palettes build their menus with this class, and TileEditing needs the palettes
        menu.add(item(
            "Copy as New Type...",
            () -> getBean(TileEditing.class).copyAsNewType(getBean(GameEditorWindow.class), tile)
        ));
        menu.addSeparator();
        if (tile.getContext() == WORLD_MAP) {
            menu.add(item("Create NPC from Tile...", () -> tileStampCreation.createEnemyFrom(tile)));
        } else {
            menu.add(item("Create Enemy from Tile...", () -> tileStampCreation.createEnemyFrom(tile)));
            menu.add(item("Create Object from Tile...", () -> tileStampCreation.createObjectFrom(tile)));
            if (tile.getType() == OBJECT_INTERACTIVE_SINGLE) {
                menu.add(item(CREATE_VARIANT, () -> createVariantOf(tile)));
            }
        }
        menu.addPopupMenuListener(new GivingUpListener(menu));
        return menu;
    }

    /** Looked up on use, as the palettes build their menus with this class and Create Variant needs the palettes. */
    private void createVariantOf(final Tile tile) {
        final Optional<LevelObjectRecord> record = getBean(LevelObjectService.class)
            .findByTile(tile)
            .filter(found -> found.getType() != null);
        if (record.isEmpty()) {
            showMessageDialog(
                getBean(GameEditorWindow.class),
                "This tile stands for no level object yet. Give it a level object type first.",
                "No Level Object",
                INFORMATION_MESSAGE
            );
            return;
        }
        getBean(ColorVariantWindows.class).openCreation(new LevelObjectSource(record.get(), tile));
    }

    private JMenuItem item(final String text, final Runnable action) {
        final JMenuItem item = new JMenuItem(text);
        item.addActionListener(event -> action.run());
        return item;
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
