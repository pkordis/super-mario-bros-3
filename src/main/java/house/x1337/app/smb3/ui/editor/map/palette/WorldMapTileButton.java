package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TileButton;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapActiveLayerMenu;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/** A world map tile in its palette, gated by the world map layer its type owns. */
public class WorldMapTileButton extends TileButton {
    public WorldMapTileButton(final Tile tile) {
        super(tile);
    }

    @Override
    public LevelSceneLayerType getOwningLayer() {
        return null;
    }

    public WorldMapLayerType getOwningWorldMapLayer() {
        return getTile().getType() == null ? null : getTile().getType().getWorldMapLayerOwningType();
    }

    @Override
    protected boolean activateOwningLayer() {
        final WorldMapLayerType owningLayer = getOwningWorldMapLayer();
        return owningLayer != null && getBean(WorldMapActiveLayerMenu.class).activate(owningLayer);
    }

    @Override
    protected String owningLayerLabel() {
        final WorldMapLayerType owningLayer = getOwningWorldMapLayer();
        return owningLayer == null ? null : owningLayer.getLabel();
    }
}
