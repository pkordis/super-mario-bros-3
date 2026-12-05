package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

/** What a world map Level sits on: a level tile on Paths and Levels, or an NPC on Active Map Objects. */
@Getter
@GameEnum
public enum LevelAnchor {
    NPC,
    TILE;

    private String label;
}
