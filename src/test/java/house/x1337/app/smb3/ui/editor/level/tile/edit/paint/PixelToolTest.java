package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.COLOR_ERASER;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.COLOR_FILLER;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool.PIXEL_DRAWER;
import static org.assertj.core.api.Assertions.assertThat;

class PixelToolTest {
    @Test
    @DisplayName("The tools' positions are unique and contiguous from 0")
    void positionsAreContiguous() {
        // Execute & Verify
        assertThat(Arrays.stream(PixelTool.values()).map(PixelTool::getPosition))
            .containsExactlyInAnyOrder(0, 1, 2);
    }

    @Test
    @DisplayName("The Tools panel lists the eraser, then the filler under it, then the pixel drawer")
    void theToolsPanelOrder() {
        // Prepare
        final TileToolsPanel panel = new TileToolsPanel();

        // Execute & Verify
        assertThat(panel.getComponents()).containsExactly(
            panel.buttonOf(COLOR_ERASER),
            panel.buttonOf(COLOR_FILLER),
            panel.buttonOf(PIXEL_DRAWER)
        );
    }

    @Test
    @DisplayName("The tool buttons are all as wide as the widest of them")
    void theToolButtonsHaveOneWidth() {
        // Prepare
        final TileToolsPanel panel = new TileToolsPanel();
        final int widest = Arrays.stream(PixelTool.values())
            .mapToInt(tool -> panel.buttonOf(tool).getPreferredSize().width)
            .max()
            .orElseThrow();

        // Execute
        panel.setSize(panel.getPreferredSize());
        panel.doLayout();

        // Verify
        assertThat(Arrays.stream(PixelTool.values()).map(tool -> panel.buttonOf(tool).getWidth()))
            .as("Every button is laid out at the widest one's width")
            .containsOnly(widest);
    }
}
