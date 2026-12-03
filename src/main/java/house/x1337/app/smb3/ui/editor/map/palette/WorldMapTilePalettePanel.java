package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileContextMenu;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TileButton;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TileTypePalettePanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;

import javax.swing.event.ChangeListener;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;

/** The world map Tiles palette: the typed world map tiles, gated by the active map tab's active layer. */
@Singleton
public class WorldMapTilePalettePanel extends TileTypePalettePanel {
    private final WorldMapTabs worldMapTabs;

    public WorldMapTilePalettePanel(
        final TileService tileService,
        final WorldMapTabs worldMapTabs,
        final PaletteSelectionService paletteSelectionService,
        final TileContextMenu tileContextMenu
    ) {
        super(tileService, paletteSelectionService, tileContextMenu);
        this.worldMapTabs = worldMapTabs;
    }

    @Override
    public GameContext getContext() {
        return WORLD_MAP;
    }

    @Override
    protected TileButton createButton(final Tile tile) {
        return new WorldMapTileButton(tile).showingItsThumbnail();
    }

    @Override
    protected boolean isOutOfActiveLayer(final TileType type) {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        return !type.isPaintableOnWorldMapLayer(tab == null ? null : tab.getActiveLayerType());
    }

    @Override
    protected void addActiveTabListener(final ChangeListener listener) {
        worldMapTabs.addActiveTabListener(listener);
    }
}
