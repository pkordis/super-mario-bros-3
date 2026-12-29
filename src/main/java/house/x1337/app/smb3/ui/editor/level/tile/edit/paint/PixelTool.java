package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

/** What a click on the pixel editor does. The Tools panel lists the tools in the order of their {@code position}. */
@Getter
@GameEnum
public enum PixelTool {
    COLOR_ERASER,
    COLOR_FILLER,
    PIXEL_DRAWER;

    private int position;
    private String label;
    private String toolTip;
}
