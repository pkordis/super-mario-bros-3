package house.x1337.app.smb3.ui.editor.level.pane;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemiesPalettePanel;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.virtualobject.palette.VirtualObjectsPalettePanel;
import house.x1337.app.smb3.ui.editor.pane.PalettesPane;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;

import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

@Singleton
public class LevelScenePalettesPane extends PalettesPane {
    public LevelScenePalettesPane(
        final TilePalettePanel tilePalettePanel,
        final EnemiesPalettePanel enemiesPalettePanel,
        final VirtualObjectsPalettePanel virtualObjectsPalettePanel
    ) {
        addTab(null, createTilesIcon(), tilePalettePanel, "Tile palette - pick tiles to paint");
        addTab(null, createEnemyIcon(), enemiesPalettePanel, "Enemies - pick an enemy to place");
        addTab(
            null,
            createVirtualObjectIcon(),
            virtualObjectsPalettePanel,
            "Virtual objects - pick one to place"
        );

        // The NPC layer may have become active (or stopped being) while another tab was showing.
        addChangeListener(event -> {
            if (getSelectedComponent() == enemiesPalettePanel) {
                enemiesPalettePanel.syncEnabledState();
            } else if (getSelectedComponent() == virtualObjectsPalettePanel) {
                virtualObjectsPalettePanel.syncEnabledState();
            }
        });
    }

    @Override
    public boolean appliesTo(final BaseEditorTab activeTab) {
        return activeTab instanceof LevelSceneEditorTab;
    }

    /** A small Goomba-brown silhouette, enough to tell the two palettes apart at tab size. */
    private static ImageIcon createEnemyIcon() {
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

    /** An empty outline in the pipe portals' colour, like the stamps the tab holds. */
    private static ImageIcon createVirtualObjectIcon() {
        final int size = 12;
        final BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g2 = img.createGraphics();
        g2.setColor(VirtualObjectType.PIPE_PORTAL_HORIZONTAL.getColour());
        g2.setStroke(new BasicStroke(2f));
        g2.drawRect(1, 3, size - 2, size - 6);
        g2.dispose();
        return new ImageIcon(img);
    }
}
