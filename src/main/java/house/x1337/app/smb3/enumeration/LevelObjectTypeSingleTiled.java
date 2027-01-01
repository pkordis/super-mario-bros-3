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
    WATER,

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
    SUPER_MUSHROOM,

    // Decorations
    CABLE_COG,

    // Markers
    TREASURE_BOX;

    private final boolean singleTiled = true;
    private String label;
    private String picture;
    private Class<? extends LevelObject> instanceType;
    private ConfigurableVariant.VariantData variantData;

    /**
     * Whether an object of this type is solid to whatever walks, rises or falls into it: the solid dummy objects and
     * the blocks, except the pressed switch and the warp note block, which the game never makes solid.
     */
    public boolean isSolid() {
        return switch (this) {
            case BRICK_BLOCK_NO_REWARD,
                 BRICK_BLOCK_WITH_REWARD,
                 BRICK_SWITCH_BLOCK_SPAWNER,
                 EMPTY_BLOCK,
                 NOTE_BLOCK_NO_REWARD,
                 NOTE_BLOCK_WITH_REWARD,
                 QUESTION_BLOCK,
                 QUESTION_SWITCH_BLOCK_SPAWNER,
                 SOLID_OBJECT,
                 SWITCH_BLOCK,
                 WALL_SPIKE,
                 WOOD_BLOCK_NO_REWARD,
                 WOOD_BLOCK_WITH_REWARD -> true;
            case CABLE_COG,
                 COIN_FLIPPING,
                 FIRE_FLOWER,
                 LAVA,
                 NOTE_BLOCK_WARP,
                 ONE_UP_MUSHROOM,
                 PRESSED_SWITCH_BLOCK,
                 STARMAN,
                 SUPER_LEAF,
                 SUPER_MUSHROOM,
                 TREASURE_BOX,
                 WATER -> false;
        };
    }
}
