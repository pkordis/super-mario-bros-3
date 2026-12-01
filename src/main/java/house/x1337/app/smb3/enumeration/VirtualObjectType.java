package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.awt.Color;

@Getter
@GameEnum
public enum VirtualObjectType {
    LEVEL_COMPLETION_CARD,
    PIPE_PORTAL_HORIZONTAL,
    PIPE_PORTAL_VERTICAL,
    RENDERING_STARTER,
    SPAWN_POINT;

    private VirtualObjectCategory category;
    private Color colour;
    private int rows;
    private int columns;
    private String label;
}
