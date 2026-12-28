package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.MovingArea;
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

import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;

@Entity(
    value = "levelScenes"
)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public final class LevelSceneRecord implements Serializable {
    @Id
    private String id;
    private String title;
    private String description;
    private int rows;
    private int columns;
    private long updatedAt;
    private Coordinates renderingStarter;
    private Coordinates spawnPoint;
    private Coordinates toadSpawnPoint;
    private MovingArea movingArea;
    private Coordinates levelCompletionCard;
    private MusicTrack backgroundMusic;
    @Builder.Default
    private ScrollMode scrollMode = PLAYER_DRIVEN;
    @Builder.Default
    private LevelType type = DEFAULT;
    private List<CameraTimelineEntryRecord> cameraTimeline;
    @Builder.Default
    private VerticalScrollMode verticalScrollMode = FREE;
    @Singular
    private Map<String, LevelSceneLayerData> layers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static final class LevelSceneLayerData implements Serializable {
        private LevelSceneLayerType type;
        private int[] tileIds;
        private List<EnemyPlacementRecord> enemyPlacements;
        private List<ObjectPlacementRecord> objectPlacements;
    }
}
