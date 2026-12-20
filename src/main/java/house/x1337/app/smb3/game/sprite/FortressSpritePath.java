package house.x1337.app.smb3.game.sprite;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Finds the fortress version of a sprite: the file with the same path below {@value #FORTRESS_ROOT} as the default one
 * has below {@value #SPRITES_ROOT}. Paths may carry the {@value #CLASSPATH_PREFIX} prefix.
 */
public final class FortressSpritePath {
    static final String CLASSPATH_PREFIX = "classpath:";
    static final String FORTRESS_ROOT = "sprites/fortress/";
    static final String SPRITES_ROOT = "sprites/";

    private final Map<String, Boolean> found = new ConcurrentHashMap<>();

    /** @return the path of the fortress version of the sprite at {@code path}, when there is one */
    public Optional<String> findFor(final String path) {
        final int root = path.indexOf(SPRITES_ROOT);
        if (root < 0 || path.startsWith(FORTRESS_ROOT, root)) {
            return Optional.empty();
        }
        final String version = path.substring(0, root) + FORTRESS_ROOT + path.substring(root + SPRITES_ROOT.length());
        return found.computeIfAbsent(version, this::exists) ? Optional.of(version) : Optional.empty();
    }

    private boolean exists(final String path) {
        String name = path.startsWith(CLASSPATH_PREFIX) ? path.substring(CLASSPATH_PREFIX.length()) : path;
        while (name.startsWith("/")) {
            name = name.substring(1);
        }
        return FortressSpritePath.class.getClassLoader().getResource(name) != null;
    }
}
