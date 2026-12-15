package house.x1337.app.smb3.game.object.level.placement;

import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
public class PlacedEntity {
    private final Coordinates coordinates;
    private boolean spawned = false;

    public void markSpawned() {
        spawned = true;
    }

    public void release() {
        spawned = false;
    }
}
