package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.awt.Color;

@Getter
@GameEnum
public enum VirtualObjectType {
    DOOR,
    LEVEL_COMPLETION_CARD,
    MARIO_SPAWN_POINT,
    PORTAL_HORIZONTAL,
    PORTAL_VERTICAL,
    PORTAL_WARP,
    RENDERING_STARTER,
    TOAD_SPAWN_POINT,
    VIEWPORT_TOP,
    WOODEN_PLATFORM_BEHAVIOUR;

    private VirtualObjectCategory category;
    private Color colour;
    private int rows;
    private int columns;
    private String label;
    private boolean pipe;
}
