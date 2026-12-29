package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.TileColourPickerPanel;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.TileToolsPanel;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;

import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.COLOR_ERASER;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.PIXEL_DRAWER;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.EAST;
import static java.awt.BorderLayout.WEST;

/**
 * A tile's pixels, or a whole stamp's, with the Tools panel on their left and the Color Picker on their right. One tool
 * is in use at a time, the eraser when the panel opens. Picking a color while the eraser is in use switches to the
 * pixel drawer; the filler and the drawer keep the color picked when another tool is chosen.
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
        toolsPanel.onTool(this::useTool);
        colourPickerPanel.onColour(this::useColour);
        useTool(COLOR_ERASER);
    }

    public void loadTile(final Tile tile) {
        grid.loadTile(tile);
    }

    /** Shows a whole stamp's pixels, {@code width} by {@code height} of them, row by row, to edit. */
    public void loadStamp(
        final int[] pixels,
        final int width,
        final int height
    ) {
        grid.loadPixels(pixels, width, height);
    }

    public int[] getWorkingPixels() {
        return grid.getWorkingPixels();
    }

    void paintAt(final Coordinates pixel) {
        grid.paintAt(pixel);
    }

    private void useTool(final PixelTool tool) {
        grid.useTool(tool);
        toolsPanel.select(tool);
    }

    private void useColour(final Color colour) {
        grid.useColour(colour);
        if (toolsPanel.selected() == COLOR_ERASER) {
            useTool(PIXEL_DRAWER);
        }
    }
}
