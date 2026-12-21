package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.dizitart.no2.repository.annotations.Entity;
import org.dizitart.no2.repository.annotations.Id;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * An enemy stamp as stored. {@link #context} is its type's context, written on every save so the stamps of one context
 * can be queried; the type stays the authority when a stamp is read back.
 */
@Entity(
    value = "enemies"
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class EnemyRecord implements Serializable {
    @Id
    private String id;
    private String description;
    private EnemyType enemyType;
    private GameContext context;
    private int rows;
    private int columns;
    private int[] tileIds;
    private Coordinates renderingStarter;
    private long updatedAt;

    @Builder.Default
    private Map<String, Object> data = new HashMap<>();
}
