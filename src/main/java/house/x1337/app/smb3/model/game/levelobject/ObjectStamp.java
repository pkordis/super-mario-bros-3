package house.x1337.app.smb3.model.game.levelobject;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A neutral multi-tiled level object, such as a wooden platform, built from an image: its parts and its type. */
@Data
@Builder
@Prototype
@NoArgsConstructor
@AllArgsConstructor
public final class ObjectStamp implements ObjectStampCapabilities {
    @Builder.Default
    private String id = UUID.randomUUID().toString();
    private String description;
    private LevelObjectTypeMultiTiled objectType;
    private Tile[][] tiles;
    private Coordinates renderingStarter;
    private long updatedAt;

    @Builder.Default
    private Map<String, Object> data = new HashMap<>();
}
