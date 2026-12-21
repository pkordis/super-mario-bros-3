package house.x1337.app.smb3.enumeration.enemy;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import lombok.Getter;

/**
 * The kinds of enemy a stamp can be. A level scene enemy has a level object type and a mode; a world map NPC has
 * neither. {@link #getContext()} says where a type is used.
 */
@Getter
@GameEnum
public enum EnemyType {
    AIRSHIP,
    BATTLESHIP,
    BOOMERANG_BRO,
    BOOMERANG_BROTHER_BLUE,
    BOOMERANG_BROTHER_GREEN,
    BOOM_BOOM,
    BOOM_BOOM_FLYING,
    CANOE,
    COIN_SHIP,
    DRY_BONES,
    FIRE_BRO,
    GOOMBA_NORMAL,
    GOOMBA_PIPE_RIGHT,
    GOOMBA_RED,
    HAMMER_BRO,
    HELP_BUBBLE,
    KOOPA_PARATROOPA_GREEN,
    KOOPA_PARATROOPA_RED,
    KOOPA_TROOPA_GREEN,
    KOOPA_TROOPA_RED,
    LOCK,
    MAP_PIRANHA_PLANT,
    N_SPADE,
    PARA_GOOMBA_NORMAL,
    PARA_GOOMBA_RED,
    PIRANHA_PLANT_GREEN,
    PIRANHA_PLANT_RED,
    PODOBOO,
    PODOBOO_CASTLE,
    PODOBOO_HAND_TRAP,
    ROTO_DISC,
    SLEDGE_BRO,
    TANK,
    VENUS_FIRE_TRAP_GREEN,
    VENUS_FIRE_TRAP_RED,
    WHITE_TOAD_HOUSE;

    private EnemyMode mode;
    private GameContext context;
    private LevelObjectType levelObjectType;
    private String label;

    public boolean isPlacedOnTheGrid() {
        return this == GOOMBA_PIPE_RIGHT;
    }

    /** A Hammer Bro. or one of his brothers, which patrol the world map's paths. */
    public boolean isMapBrother() {
        return this == HAMMER_BRO || this == BOOMERANG_BRO || this == FIRE_BRO || this == SLEDGE_BRO;
    }

    public boolean isMapLock() {
        return this == LOCK;
    }

    public boolean belongsTo(final GameContext gameContext) {
        return context == gameContext;
    }
}
