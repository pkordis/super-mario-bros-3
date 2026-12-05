package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * A place on a world map, a level tile or an NPC on {@link #cell}, linked to the level scene it starts. Only a Level
 * on a numbered level tile has a {@link #number} other than 0.
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public final class Level {
    @Builder.Default
    private String id = UUID.randomUUID().toString();
    private String worldMapId;
    private LevelAnchor anchor;
    private Coordinates cell;
    private int number;
    private String levelSceneId;

    public boolean isAt(final LevelAnchor anchor, final Coordinates cell) {
        return this.anchor == anchor && this.cell.equals(cell);
    }
}
