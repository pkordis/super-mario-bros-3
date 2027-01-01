package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;
import org.dizitart.no2.repository.annotations.Entity;
import org.dizitart.no2.repository.annotations.Id;

import java.io.Serializable;
import java.util.List;

@Entity(
    value = "levels"
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldNameConstants
public final class LevelRecord implements Serializable {
    @Id
    private String id;
    private String worldMapId;
    private LevelAnchor anchor;
    private Coordinates cell;
    private int number;
    private String levelSceneId;
    private Integer time;
    private String toadHouseTreasureMode;
    private List<String> toadHouseChestItems;
    private String toadHouseType;
    private Coordinates lockCell;
    private LevelType type;
    private String description;
    private List<String> brotherLevelIds;
}
