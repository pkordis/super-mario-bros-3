package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.Z_STEP_BETWEEN_LAYERS;

@Getter
@GameEnum
public enum WorldMapLayerType {
    BACKGROUND,
    DECORATIONS,
    PATHS_AND_LEVELS,
    NON_PLAYABLE_CHARACTERS;

    private int order;
    private String label;
    @Getter(lazy = true)
    private final float z = initZ();

    private float initZ() {
        return getOrder() * Z_STEP_BETWEEN_LAYERS;
    }
}
