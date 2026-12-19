package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import lombok.RequiredArgsConstructor;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.awt.Cursor.CROSSHAIR_CURSOR;
import static java.awt.event.KeyEvent.KEY_PRESSED;
import static java.awt.event.KeyEvent.VK_ESCAPE;
import static java.awt.event.MouseEvent.MOUSE_PRESSED;
import static javax.swing.SwingUtilities.invokeLater;
import static javax.swing.SwingUtilities.isRightMouseButton;

/**
 * Replace With...: once armed with the tile to replace, the next left click on a Tiles palette tile picks the tile
 * that replaces it, and {@link TileEditing#replaceWith} takes over. A right click anywhere, or Esc, gives up. While
 * armed nothing else is armed in the palettes, and the editor shows a crosshair. See kb/editor.md, "Replace With".
 */
@Singleton
@RequiredArgsConstructor
public class TileReplacementPicker {
    private final PaletteSelectionService paletteSelectionService;

    private Tile source;
    private AWTEventListener rightClickListener;
    private KeyEventDispatcher escapeDispatcher;

    public void arm(final Tile tile) {
        cancel();
        source = tile;
        paletteSelectionService.clearSelection();
        // Later, so a right click that opens a tile's menu meets the picker still armed (TileContextMenu)
        rightClickListener = event -> {
            if (event instanceof final MouseEvent mouse
                && mouse.getID() == MOUSE_PRESSED
                && isRightMouseButton(mouse)) {
                invokeLater(this::cancel);
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(rightClickListener, AWTEvent.MOUSE_EVENT_MASK);
        escapeDispatcher = event -> {
            if (event.getID() == KEY_PRESSED && event.getKeyCode() == VK_ESCAPE) {
                cancel();
                return true;
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(escapeDispatcher);
        showCursor(Cursor.getPredefinedCursor(CROSSHAIR_CURSOR));
    }

    public boolean isArmed() {
        return source != null;
    }

    /**
     * Picks {@code target} as the replacement, unless it is the armed tile itself, which only gives up.
     *
     * @return whether the click was the picker's: always while armed
     */
    public boolean pick(
        final Component parent,
        final Tile target
    ) {
        if (source == null) {
            return false;
        }
        final Tile replaced = source;
        cancel();
        if (replaced.getId() != target.getId()) {
            getBean(TileEditing.class).replaceWith(parent, replaced, target);
        }
        return true;
    }

    public void cancel() {
        if (source == null) {
            return;
        }
        source = null;
        Toolkit.getDefaultToolkit().removeAWTEventListener(rightClickListener);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(escapeDispatcher);
        rightClickListener = null;
        escapeDispatcher = null;
        showCursor(null);
    }

    private void showCursor(final Cursor cursor) {
        for (final Window window : Window.getWindows()) {
            if (window.isDisplayable()) {
                window.setCursor(cursor);
            }
        }
    }
}
