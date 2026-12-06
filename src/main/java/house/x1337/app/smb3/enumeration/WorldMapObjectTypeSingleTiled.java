package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

/** A world map object one tile in size. Its tile is stored with {@link #getTileType()}, which says its layer. */
@Getter
@GameEnum
public enum WorldMapObjectTypeSingleTiled {
    DANCING_BUSH;

    private String label;
    private TileType tileType;
}
