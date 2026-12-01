package house.x1337.app.smb3.enumeration.enemy;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import lombok.Getter;

@Getter
@GameEnum
public enum EnemyType {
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
    VENUS_FIRE_TRAP_RED;

    private String label;
    private LevelObjectType levelObjectType;
    private EnemyMode mode;

    public boolean isPlacedOnTheGrid() {
        return this == GOOMBA_PIPE_RIGHT;
    }
}
