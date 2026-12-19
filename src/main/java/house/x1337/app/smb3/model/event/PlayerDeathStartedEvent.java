package house.x1337.app.smb3.model.event;

import house.x1337.app.smb3.enumeration.PlayerDeathKind;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PlayerDeathStartedEvent extends GameEvent {
    private final PlayerDeathKind kind;
}
