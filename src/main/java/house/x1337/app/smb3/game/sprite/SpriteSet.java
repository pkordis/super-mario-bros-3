package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.annotation.Singleton;
import lombok.Getter;

/**
 * The sprites a level run is drawn with: the default ones, or the fortress ones of a fortress run. A sprite with no
 * fortress version looks the same in both. See kb/fortress.md, "The fortress sprites".
 */
@Getter
@Singleton
public class SpriteSet {
    private final FortressSpritePath fortressSpritePath = new FortressSpritePath();
    private boolean fortress;

    /** @return whether the selection changed */
    public boolean select(final boolean fortressSprites) {
        final boolean changed = fortress != fortressSprites;
        fortress = fortressSprites;
        return changed;
    }

    /** @return the path to load for the sprite at {@code path}: its fortress version in a fortress run, if any */
    public String resolve(final String path) {
        return fortress ? fortressSpritePath.findFor(path).orElse(path) : path;
    }
}
