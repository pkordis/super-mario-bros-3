package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.variant.ConfigurableVariant;
import house.x1337.app.smb3.game.object.level.variant.LevelObjectVariantsAware;
import lombok.Getter;

@Getter
@GameEnum
public enum LevelObjectTypeSingleTiled implements LevelObjectType, LevelObjectVariantsAware {
    // Dummy Objects
    LAVA,
    SOLID_OBJECT,
    WALL_SPIKE,

    // Blocks
    BRICK_BLOCK_NO_REWARD,
    BRICK_BLOCK_WITH_REWARD,
    BRICK_SWITCH_BLOCK_SPAWNER,
    EMPTY_BLOCK,
    NOTE_BLOCK_NO_REWARD,
    NOTE_BLOCK_WARP,
    NOTE_BLOCK_WITH_REWARD,
    PRESSED_SWITCH_BLOCK,
    QUESTION_BLOCK,
    QUESTION_SWITCH_BLOCK_SPAWNER,
    SWITCH_BLOCK,
    WOOD_BLOCK_NO_REWARD,
    WOOD_BLOCK_WITH_REWARD,

    // Rewards
    COIN_FLIPPING,
    FIRE_FLOWER,
    ONE_UP_MUSHROOM,
    STARMAN,
    SUPER_LEAF,
    SUPER_MUSHROOM;

    private final boolean singleTiled = true;
    private String label;
    private String picture;
    private Class<? extends LevelObject> instanceType;
    private ConfigurableVariant.VariantData variantData;
}
