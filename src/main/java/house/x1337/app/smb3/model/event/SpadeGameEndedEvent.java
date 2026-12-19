package house.x1337.app.smb3.model.event;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** The spade game is over, won or lost, and the screen is ready to fade back to the map. */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpadeGameEndedEvent extends GameEvent {
}
