package house.x1337.app.smb3.model.event;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** Published when the player takes what a beaten boss leaves behind, which plays the victory jingle. */
@Data
@EqualsAndHashCode(callSuper = true)
public class BossVictoryEvent extends GameEvent {
}
