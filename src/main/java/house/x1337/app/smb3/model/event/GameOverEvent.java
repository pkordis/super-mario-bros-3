package house.x1337.app.smb3.model.event;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** The player died with no lives left. */
@Data
@EqualsAndHashCode(callSuper = true)
public class GameOverEvent extends GameEvent {
}
