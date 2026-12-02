package house.x1337.app.smb3.ui.editor.map.pane;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapTilePalettePanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.pane.PalettesPane;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;

@Singleton
public class WorldMapPalettesPane extends PalettesPane {
    public WorldMapPalettesPane(final WorldMapTilePalettePanel tilePalettePanel) {
        addTab(null, createTilesIcon(), tilePalettePanel, "Map tile palette - pick tiles to paint");
    }

    @Override
    public boolean appliesTo(final BaseEditorTab activeTab) {
        return activeTab instanceof WorldMapEditorTab;
    }
}
