package house.x1337.app.smb3.ui.editor.pane;

import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;

import javax.swing.ImageIcon;
import javax.swing.JTabbedPane;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * The palettes one kind of editor tab works with. {@link EditorContentPane} shows the one that applies to the active
 * tab, on the left of the editor.
 */
public abstract class PalettesPane extends JTabbedPane {
    protected PalettesPane() {
        super(TOP);
        setMinimumSize(new Dimension(200, 0));
        setPreferredSize(new Dimension(220, 0));
    }

    public abstract boolean appliesTo(BaseEditorTab activeTab);

    /** A small blue checkerboard, the Tiles palette's tab icon in every pane. */
    protected ImageIcon createTilesIcon() {
        final int size = 12;
        final BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(100, 149, 237)); // cornflower blue
        g2.fillRect(0, 0, size / 2, size / 2);
        g2.fillRect(size / 2, size / 2, size / 2, size / 2);
        g2.setColor(new Color(70, 130, 180)); // steel blue
        g2.fillRect(size / 2, 0, size / 2, size / 2);
        g2.fillRect(0, size / 2, size / 2, size / 2);
        g2.dispose();
        return new ImageIcon(img);
    }
}
