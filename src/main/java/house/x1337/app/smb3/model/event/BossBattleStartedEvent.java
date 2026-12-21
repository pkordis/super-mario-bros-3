package house.x1337.app.smb3.model.event;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** Published when a boss wakes up for the fight, which has its own music. */
@Data
@EqualsAndHashCode(callSuper = true)
public class BossBattleStartedEvent extends GameEvent {
}
