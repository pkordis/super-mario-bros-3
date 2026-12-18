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

    /** A small red mushroom cap, the objects palettes' tab icon. */
    protected ImageIcon createObjectsIcon() {
        final int size = 12;
        final BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(200, 40, 30));
        g2.fillArc(0, 0, size, size, 0, 180);
        g2.setColor(new Color(240, 220, 190));
        g2.fillRect(3, size / 2, size - 6, size / 2 - 1);
        g2.dispose();
        return new ImageIcon(img);
    }

    /** A small Goomba-brown silhouette, the enemy palettes' tab icon in every pane. */
    protected ImageIcon createEnemyIcon() {
        final int size = 12;
        final BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(173, 97, 34)); // goomba brown
        g2.fillOval(1, 1, size - 2, size - 4);
        g2.setColor(new Color(99, 55, 19)); // darker feet
        g2.fillRect(1, size - 4, 4, 3);
        g2.fillRect(size - 5, size - 4, 4, 3);
        g2.dispose();
        return new ImageIcon(img);
    }
}
