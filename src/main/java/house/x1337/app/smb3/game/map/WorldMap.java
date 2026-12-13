package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.game.TitledEntry;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class WorldMap implements TitledEntry {
    @Builder.Default
    private String id = UUID.randomUUID().toString();
    private int number;
    private String title;
    private String description;
    private WorldMapDimensions dimensions;
    private long updatedAt;
    private MusicTrack backgroundMusic;
    @Builder.Default
    private Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);

    public WorldMapLayer getLayer(final WorldMapLayerType type) {
        return layers.get(type);
    }

    public void playBackgroundMusic() {
        if (backgroundMusic != null) {
            getBean(SoundPlayer.class).play(backgroundMusic);
        } else {
            getBean(SoundPlayer.class).stopMusic();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static final class WorldMapLayer {
        private WorldMapLayerType type;
        private boolean visible;
        private Tile[][] tiles;
        @Builder.Default
        private List<EnemyPlacement> enemyPlacements = new ArrayList<>();
    }
}
