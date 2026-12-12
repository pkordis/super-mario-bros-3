package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.variant.ConfigurableVariant;
import lombok.Getter;

@Getter
@GameEnum
public enum LevelObjectTypeMultiTiled implements LevelObjectType {
    BOOMERANG,
    BOOMERANG_BROTHER,
    BRICK_BLOCK,
    EMPTY_BLOCK,
    GOOMBA,
    GOOMBA_PIPE_RIGHT_NORMAL,
    KOOPA_PARATROOPA,
    KOOPA_TROOPA,
    MINI_GOOMBA,
    PARA_GOOMBA,
    PIRANHA_FIREBALL,
    PIRANHA_PLANT,
    VENUS_FIRE_TRAP;

    private final boolean singleTiled = false;
    private String label;
    private Class<? extends LevelObject> instanceType;
    private final ConfigurableVariant.VariantData variantData = null;
}
