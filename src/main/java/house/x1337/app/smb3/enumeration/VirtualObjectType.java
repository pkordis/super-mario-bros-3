package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.awt.Color;

@Getter
@GameEnum
public enum VirtualObjectType {
    LEVEL_COMPLETION_CARD,
    PORTAL_HORIZONTAL,
    PORTAL_VERTICAL,
    PORTAL_WARP,
    RENDERING_STARTER,
    SPAWN_POINT,
    WOODEN_PLATFORM_BEHAVIOUR;

    private VirtualObjectCategory category;
    private Color colour;
    private int rows;
    private int columns;
    private String label;
    private boolean pipe;
}
