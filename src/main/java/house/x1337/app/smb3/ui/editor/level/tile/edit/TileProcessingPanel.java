package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.TileColourPickerPanel;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.TileToolsPanel;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.EAST;
import static java.awt.BorderLayout.WEST;

/**
 * The tile's pixels with the Tools panel on their left and the Color Picker on their right. Either the color eraser
 * or one color is in use: picking a color turns the eraser off, and the eraser clears the color picked. The eraser
 * is in use when the panel opens.
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class TileProcessingPanel extends JPanel {
    private final TilePixelGrid grid = new TilePixelGrid();
    private final TileToolsPanel toolsPanel = new TileToolsPanel();
    private final TileColourPickerPanel colourPickerPanel = new TileColourPickerPanel();

    @PostConstruct
    void init() {
        setLayout(new BorderLayout(6, 0));
        final JPanel gridHolder = new JPanel();
        gridHolder.add(grid);
        add(toolsPanel, WEST);
        add(gridHolder, CENTER);
        add(colourPickerPanel, EAST);
        toolsPanel.onEraser(this::useEraser);
        colourPickerPanel.onColour(this::useColour);
        useEraser();
    }

    public void loadTile(final Tile tile) {
        grid.loadTile(tile);
    }

    public int[] getWorkingPixels() {
        return grid.getWorkingPixels();
    }

    void paintAt(final Coordinates pixel) {
        grid.paintAt(pixel);
    }

    private void useEraser() {
        grid.useEraser();
        toolsPanel.setEraserSelected(true);
        colourPickerPanel.clearSelection();
    }

    private void useColour(final Color colour) {
        grid.useColour(colour);
        toolsPanel.setEraserSelected(false);
    }
}
