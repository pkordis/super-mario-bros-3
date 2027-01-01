package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * A place on a world map, a level tile or an NPC on {@link #cell}, linked to the level scene it starts. Only a Level
 * on a numbered level tile has a {@link #number} other than 0. Its {@link #time} is the countdown the level starts
 * with, in timer steps, 0 for none; a Toad House also keeps what its chests give, and a fortress the cell of the
 * lock it opens ({@link #lockCell}, {@code null} for none). Its {@link #type} is that of the scene it starts. A
 * {@link #description} says what it is about. A Hammer Bro variant's Level names the Levels of the brothers whose
 * battle it replaces ({@link #brotherLevelIds}).
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public final class Level {
    public static final int DEFAULT_TIME = 300;
    public static final int HIGHEST_TIME = 999;

    @Builder.Default
    private String id = UUID.randomUUID().toString();
    private String worldMapId;
    private LevelAnchor anchor;
    private Coordinates cell;
    private int number;
    private String levelSceneId;
    @Builder.Default
    private int time = DEFAULT_TIME;
    private ToadHouseTreasure toadHouseTreasure;
    private Coordinates lockCell;
    @Builder.Default
    private LevelType type = LevelType.DEFAULT;
    private String description;
    @Builder.Default
    private List<String> brotherLevelIds = List.of();

    public boolean isAt(
        final LevelAnchor anchor,
        final Coordinates cell
    ) {
        return this.anchor == anchor && this.cell.equals(cell);
    }
}
