package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.variant.ConfigurableVariant;
import lombok.Getter;

@Getter
@GameEnum
public enum LevelObjectTypeMultiTiled implements LevelObjectType {
    // Blocks
    BRICK_BLOCK,
    EMPTY_BLOCK,

    // Enemies
    GOOMBA,
    GOOMBA_PIPE_RIGHT_NORMAL,
    KOOPA_PARATROOPA,
    KOOPA_TROOPA,
    PARA_GOOMBA,
    PIRANHA_PLANT,
    VENUS_FIRE_TRAP,

    // Projectiles
    MINI_GOOMBA,
    PIRANHA_FIREBALL;

    private final boolean singleTiled = false;
    private String label;
    private Class<? extends LevelObject> instanceType;
    private final ConfigurableVariant.VariantData variantData = null;
}
