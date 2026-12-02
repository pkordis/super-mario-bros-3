package house.x1337.app.smb3.ui.editor.level.tile.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.ui.tile.Tile;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * Every Tiles palette, the level scene one and the world map one. A tile shown through here lands in the palette of
 * its own context only, and leaves any palette that held it before.
 */
@Singleton
@RequiredArgsConstructor
public class TilePalettes {
    private final List<TileTypePalettePanel> palettes;

    public void showTile(final Tile tile) {
        palettes.forEach(palette -> palette.showTile(tile));
    }

    public void addTile(final Tile tile) {
        palettes.forEach(palette -> palette.addTile(tile));
    }
}
