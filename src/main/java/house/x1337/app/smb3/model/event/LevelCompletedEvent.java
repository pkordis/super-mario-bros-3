package house.x1337.app.smb3.model.event;

import house.x1337.app.smb3.enumeration.PlayerIdentityType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/** A level is over, its card taken. The collector is the player who took it, {@code null} when unknown. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class LevelCompletedEvent extends GameEvent {
    private PlayerIdentityType collector;
}
