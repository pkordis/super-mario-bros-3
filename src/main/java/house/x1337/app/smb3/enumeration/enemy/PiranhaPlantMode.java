package house.x1337.app.smb3.enumeration.enemy;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

@Getter
@GameEnum
public enum PiranhaPlantMode implements EnemyMode {
    GREEN,
    RED;

    private String framesFolder;
    private int riseDistancePixels;
    private int boundingBoxHeightPixels;
    private int ceilingDropPixels;
}
