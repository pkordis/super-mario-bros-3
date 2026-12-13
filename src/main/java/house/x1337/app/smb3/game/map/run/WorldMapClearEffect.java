package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;

import java.util.Optional;

/** What a cleared Level tile does back on the map before it shows its {@link ClearedPanel}: a flip or a poof. */
public interface WorldMapClearEffect {
    ClearedPanel getClearedPanel();
    Level getLevel();
    Optional<SoundEffect> tick();
    boolean coversTheBadge();
    boolean isOver();

    default boolean isUnderway() {
        return !isOver();
    }
}
