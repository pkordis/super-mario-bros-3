package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.variant.ConfigurableVariant;
import lombok.Getter;

@Getter
@GameEnum
public enum VirtualLevelObjectType implements LevelObjectType {
    LEVEL_COMPLETION_CARD;

    private final boolean singleTiled = true;
    private String label;
    private Class<? extends LevelObject> instanceType;
    private final ConfigurableVariant.VariantData variantData = null;
}
