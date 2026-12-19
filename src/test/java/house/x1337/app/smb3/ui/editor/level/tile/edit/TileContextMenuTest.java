package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TileContextMenuTest {
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final TileReplacementPicker picker = mock(TileReplacementPicker.class);
    private final TileContextMenu tileContextMenu = new TileContextMenu(tileWindows, picker);
    private final Tile tile = Tile.builder().id(1001).type(SOLID).build();

    @Test
    @DisplayName("A palette tile's menu holds Edit, which opens the edit window for that tile, then Replace With...")
    void editOpensTheEditWindow() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);

        // Execute
        final JMenuItem edit = (JMenuItem) menu.getComponent(0);
        edit.doClick();

        // Verify
        assertThat(menu.getComponentCount()).isEqualTo(2);
        assertThat(edit.getText()).isEqualTo("Edit");
        assertThat(((JMenuItem) menu.getComponent(1)).getText()).isEqualTo("Replace With...");
        verify(tileWindows).openEditor(tile);
    }

    @Test
    @DisplayName("Replace With... arms the picker with the tile")
    void replaceWithArmsThePicker() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);

        // Execute
        ((JMenuItem) menu.getComponent(1)).doClick();

        // Verify
        verify(picker).arm(tile);
    }

    @Test
    @DisplayName("A right click while the picker waits gives up instead of opening the menu")
    void aRightClickWhileArmedGivesUp() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);
        when(picker.isArmed()).thenReturn(true);

        // Execute
        for (final PopupMenuListener listener : menu.getPopupMenuListeners()) {
            listener.popupMenuWillBecomeVisible(new PopupMenuEvent(menu));
        }

        // Verify
        verify(picker).cancel();
    }

    @Test
    @DisplayName("Without a replacement waiting, the menu opens as usual")
    void theMenuOpensWhenNothingWaits() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);

        // Execute
        for (final PopupMenuListener listener : menu.getPopupMenuListeners()) {
            listener.popupMenuWillBecomeVisible(new PopupMenuEvent(menu));
        }

        // Verify
        verify(picker, never()).cancel();
    }
}
