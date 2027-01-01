package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.variant.ConfigurableVariant;
import lombok.Getter;

import static house.x1337.app.smb3.enumeration.LevelObjectCategory.NEUTRAL;

/**
 * The multi-tiled level objects. A neutral one is built in the editor as an object stamp, and its stamp must be
 * {@code stampRows} by {@code stampColumns} tiles where those are set (not 0).
 */
@Getter
@GameEnum
public enum LevelObjectTypeMultiTiled implements LevelObjectType {
    BOOMERANG,
    BOOMERANG_BROTHER,
    BOOM_BOOM,
    BRICK_BLOCK,
    BUZZY_BEETLE,
    DRY_BONES,
    EMPTY_BLOCK,
    GOOMBA,
    GOOMBA_PIPE_RIGHT_NORMAL,
    HAMMER,
    HAMMER_BROTHER,
    KOOPA_PARATROOPA,
    KOOPA_TROOPA,
    MINI_GOOMBA,
    PARA_GOOMBA,
    PIRANHA_FIREBALL,
    PIRANHA_PLANT,
    PODOBOO,
    ROTO_DISC,
    VENUS_FIRE_TRAP,
    WOODEN_PLATFORM_CABLE_BOUND,
    WOODEN_PLATFORM_FREE_FALL;

    private final boolean singleTiled = false;
    private String label;
    private Class<? extends LevelObject> instanceType;
    private LevelObjectCategory category;
    private int stampRows;
    private int stampColumns;
    private final ConfigurableVariant.VariantData variantData = null;

    public boolean isNeutral() {
        return category == NEUTRAL;
    }

    /** Whether a stamp of {@code rows} by {@code columns} tiles may be of this type. */
    public boolean fitsStampOf(
        final int rows,
        final int columns
    ) {
        return (stampRows == 0 || stampRows == rows) && (stampColumns == 0 || stampColumns == columns);
    }
}
