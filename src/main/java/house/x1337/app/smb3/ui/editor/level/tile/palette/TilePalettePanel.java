package house.x1337.app.smb3.ui.editor.level.tile.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileContextMenu;

import javax.swing.event.ChangeListener;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.ui.editor.level.tile.palette.TileButton.fromTile;

/**
 * The level scene Tiles palette. Every tile type declares the layer it belongs on, and a tile may only be painted
 * while that layer is the active one, which keeps, say, brick blocks out of the static environment layer where
 * nothing can break them.
 */
@Singleton
public final class TilePalettePanel extends TileTypePalettePanel {
    private final LevelSceneTabs levelSceneTabs;

    public TilePalettePanel(
        final TileService tileService,
        final LevelSceneTabs levelSceneTabs,
        final PaletteSelectionService paletteSelectionService,
        final TileContextMenu tileContextMenu
    ) {
        super(tileService, paletteSelectionService, tileContextMenu);
        this.levelSceneTabs = levelSceneTabs;
    }

    @Override
    public GameContext getContext() {
        return LEVEL_SCENE;
    }

    @Override
    protected TileButton createButton(final Tile tile) {
        return fromTile(tile);
    }

    @Override
    protected boolean isOutOfActiveLayer(final TileType type) {
        return !type.isPaintableOn(activeLayerType());
    }

    @Override
    protected void addActiveTabListener(final ChangeListener listener) {
        levelSceneTabs.addActiveTabListener(listener);
    }

    private LevelSceneLayerType activeLayerType() {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        if (tab == null) {
            return null;
        }
        final LevelSceneLayer activeLayer = tab.getActiveLayer();
        return activeLayer == null ? null : activeLayer.getType();
    }
}
