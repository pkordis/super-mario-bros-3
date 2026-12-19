package house.x1337.app.smb3.model.event;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** The TIME-UP message has held its place long enough: the time-up death is over. */
@Data
@EqualsAndHashCode(callSuper = true)
public class TimeUpEndedEvent extends GameEvent {
}
