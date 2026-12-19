package house.x1337.app.smb3.model.event;

import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Builder
@EqualsAndHashCode(callSuper = true)
public class PortalTransitRequestedEvent extends GameEvent {
    private String portalId;
    private String inputHandlerId;
}
