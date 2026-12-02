package house.x1337.app.smb3.ui.editor.map.browse;

import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorldMapPreviewPanelTest {
    private final WorldMapPreviewPanel panel = new WorldMapPreviewPanel();

    @Test
    @DisplayName("The whole map fits the panel, its tiles shrunk to at least one pixel and never grown past full size")
    void tilesShrinkToFit() {
        // Execute & Verify
        panel.setSize(400, 300);
        panel.renderPreview(mapOf(64, 9));
        assertThat(panel.tilePixels()).as("400 / 64 columns").isEqualTo(6);

        panel.renderPreview(mapOf(256, 256));
        assertThat(panel.tilePixels()).isEqualTo(1);

        panel.setSize(4000, 3000);
        panel.renderPreview(mapOf(64, 9));
        assertThat(panel.tilePixels()).isEqualTo(16);
    }

    private WorldMap mapOf(final int columns, final int rows) {
        return WorldMap.builder().dimensions(new WorldMapDimensions(columns, rows)).build();
    }
}
