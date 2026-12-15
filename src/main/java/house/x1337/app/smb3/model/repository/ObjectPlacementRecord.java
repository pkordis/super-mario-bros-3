package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class ObjectPlacementRecord implements Serializable {
    private String stampId;
    private int column;
    private int row;
    private WoodenPlatformBehaviour behaviour;
}
