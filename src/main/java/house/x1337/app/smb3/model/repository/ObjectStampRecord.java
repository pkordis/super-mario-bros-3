package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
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

@Entity(
    value = "objectStamps"
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class ObjectStampRecord implements Serializable {
    @Id
    private String id;
    private String description;
    private LevelObjectTypeMultiTiled objectType;
    private int rows;
    private int columns;
    private int[] tileIds;
    private Coordinates renderingStarter;
    private long updatedAt;

    @Builder.Default
    private Map<String, Object> data = new HashMap<>();
}
