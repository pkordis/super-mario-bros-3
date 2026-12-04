package house.x1337.app.smb3.ui.editor.map.pane;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapNpcPalettePanel;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapTilePalettePanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.pane.PalettesPane;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;

@Singleton
public class WorldMapPalettesPane extends PalettesPane {
    public WorldMapPalettesPane(
        final WorldMapTilePalettePanel tilePalettePanel,
        final WorldMapNpcPalettePanel npcPalettePanel
    ) {
        addTab(null, createTilesIcon(), tilePalettePanel, "Map tile palette - pick tiles to paint");
        addTab(null, createEnemyIcon(), npcPalettePanel, "Map NPCs - pick an NPC to place");

        // The Active Map Objects layer may have become active (or stopped being) while another tab was showing.
        addChangeListener(event -> {
            if (getSelectedComponent() == npcPalettePanel) {
                npcPalettePanel.syncEnabledState();
            }
        });
    }

    @Override
    public boolean appliesTo(final BaseEditorTab activeTab) {
        return activeTab instanceof WorldMapEditorTab;
    }
}
