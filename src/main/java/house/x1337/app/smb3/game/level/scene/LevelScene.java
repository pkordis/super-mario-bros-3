package house.x1337.app.smb3.game.level.scene;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.level.area.MovingAreaRuntime;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.TitledEntry;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;

@Data
@Builder
@Prototype
@NoArgsConstructor
@AllArgsConstructor
public final class LevelScene implements LevelSceneCapabilities, TitledEntry {
    private final LevelSceneVibration levelSceneVibration = getBean(LevelSceneVibration.class);

    @Builder.Default
    private String id = UUID.randomUUID().toString();
    private String title;
    private String description;
    private LevelSceneDimensions dimensions;
    private long updatedAt;
    private Coordinates renderingStarter;
    private Coordinates spawnPoint;
    private Coordinates toadSpawnPoint;
    private MovingArea movingArea;
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private MovingAreaRuntime movingAreaRuntime;
    private Coordinates levelCompletionCard;
    private MusicTrack backgroundMusic;
    @Builder.Default
    private ScrollMode scrollMode = PLAYER_DRIVEN;
    @Builder.Default
    private LevelType type = DEFAULT;
    private CameraTimeline cameraTimeline;
    @Builder.Default
    private VerticalScrollMode verticalScrollMode = FREE;

    private LevelSceneLayer airLayer;
    private LevelSceneLayer airDecorationsLayer;
    private LevelSceneLayer landDecorationsLayer;
    private LevelSceneLayer staticEnvironmentLayer;
    private LevelSceneLayer interactiveObjectsLayer;
    private LevelSceneLayer nonPlayableCharactersLayer;

    @Builder.Default
    private List<Portal> portals = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static final class LevelSceneLayer implements LevelSceneLayerCapabilities {
        private LevelSceneLayerType type;
        private boolean visible;
        private Tile[][] tiles;
        @Builder.Default
        private List<EnemyPlacement> enemyPlacements = new ArrayList<>();
        @Builder.Default
        private List<ObjectPlacement> objectPlacements = new ArrayList<>();
    }
}
