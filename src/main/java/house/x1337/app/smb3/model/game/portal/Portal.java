package house.x1337.app.smb3.model.game.portal;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@Prototype
@NoArgsConstructor
@AllArgsConstructor
public final class Portal implements PortalCapabilities {
    @Builder.Default
    private String id = UUID.randomUUID().toString();
    private PortalType type;
    private String description;
    private String levelSceneId;
    private String linksToId;
    private VirtualObjectType virtualObjectType;
    private Coordinates coordinates;
}
