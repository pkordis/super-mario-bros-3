package house.x1337.app.smb3.game.object.level.enemy.placement;

import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.object.level.placement.PlacedEntity;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import java.util.Map;

@Getter
public final class PlacedEnemy extends PlacedEntity {
    private final EnemyType enemyType;
    private final Map<String, Object> data;
    private final Coordinates offsetInCell;

    public PlacedEnemy(
        final EnemyType enemyType,
        final Coordinates coordinates,
        final Map<String, Object> data,
        final Coordinates offsetInCell
    ) {
        super(coordinates);
        this.enemyType = enemyType;
        this.data = data;
        this.offsetInCell = offsetInCell;
    }
}
