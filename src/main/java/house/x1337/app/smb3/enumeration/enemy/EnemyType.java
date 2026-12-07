package house.x1337.app.smb3.enumeration.enemy;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import lombok.Getter;

import java.util.List;

/**
 * The kinds of enemy a stamp can be. A level scene enemy has a level object type and a mode; a world map NPC has
 * neither. {@link #getContext()} says where a type is used.
 */
@Getter
@GameEnum
public enum EnemyType {
    // Level Scene
    GOOMBA_NORMAL,
    GOOMBA_PIPE_RIGHT,
    GOOMBA_RED,
    KOOPA_PARATROOPA_GREEN,
    KOOPA_PARATROOPA_RED,
    KOOPA_TROOPA_GREEN,
    KOOPA_TROOPA_RED,
    PARA_GOOMBA_NORMAL,
    PARA_GOOMBA_RED,
    PIRANHA_PLANT_GREEN,
    PIRANHA_PLANT_RED,
    VENUS_FIRE_TRAP_GREEN,
    VENUS_FIRE_TRAP_RED,

    // World Map
    AIRSHIP,
    BATTLESHIP,
    BOOMERANG_BRO,
    CANOE,
    COIN_SHIP,
    FIRE_BRO,
    HAMMER_BRO,
    HELP_BUBBLE,
    MAP_PIRANHA_PLANT,
    N_SPADE,
    SLEDGE_BRO,
    TANK,
    WHITE_TOAD_HOUSE;

    private String label;
    private LevelObjectType levelObjectType;
    private EnemyMode mode;
    private List<GameContext> context;

    public boolean isPlacedOnTheGrid() {
        return this == GOOMBA_PIPE_RIGHT;
    }

    /** A Hammer Bro. or one of his brothers, which patrol the world map's paths. */
    public boolean isMapBrother() {
        return this == HAMMER_BRO || this == BOOMERANG_BRO || this == FIRE_BRO || this == SLEDGE_BRO;
    }

    public boolean belongsTo(final GameContext gameContext) {
        return context.contains(gameContext);
    }
}
