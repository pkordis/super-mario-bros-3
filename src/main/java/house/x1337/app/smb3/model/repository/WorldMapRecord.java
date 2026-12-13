package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Singular;
import org.dizitart.no2.repository.annotations.Entity;
import org.dizitart.no2.repository.annotations.Id;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Entity(
    value = "worldMaps"
)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public final class WorldMapRecord implements Serializable {
    @Id
    private String id;
    private int number;
    private String title;
    private String description;
    private int rows;
    private int columns;
    private long updatedAt;
    private MusicTrack backgroundMusic;
    @Singular
    private Map<String, WorldMapLayerData> layers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static final class WorldMapLayerData implements Serializable {
        private WorldMapLayerType type;
        private int[] tileIds;
        private List<EnemyPlacementRecord> enemyPlacements;
    }
}
