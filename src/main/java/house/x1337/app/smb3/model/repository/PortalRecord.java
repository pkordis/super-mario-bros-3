package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;
import org.dizitart.no2.repository.annotations.Entity;
import org.dizitart.no2.repository.annotations.Id;

import java.io.Serializable;

@Entity(
    value = "portals"
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldNameConstants
public final class PortalRecord implements Serializable {
    @Id
    private String id;
    private String description;
    private PortalType type;
    private VirtualObjectType virtualObjectType;
    private String levelSceneId;
    private Coordinates coordinates;
    private String linksToId;
}
