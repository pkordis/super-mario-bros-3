package house.x1337.app.smb3.model.event;

import house.x1337.app.smb3.game.map.Level;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class WorldMapLevelCompletionRequested extends GameEvent {
    private final Level level;
}
