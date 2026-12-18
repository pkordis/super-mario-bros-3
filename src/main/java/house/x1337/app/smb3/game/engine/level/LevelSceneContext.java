package house.x1337.app.smb3.game.engine.level;

import house.x1337.app.smb3.game.player.Player;

/**
 * What a kind of level scene adds to the engine's run of it, on top of the tiles, objects and players every scene has.
 * The engine sets it up once the scene's grids are built, ticks it on every simulation frame (and again, through
 * {@link #tickGameplay()}, on the frames gameplay runs), updates it once per rendered frame after the camera is placed,
 * and tears it down before the next scene or the map is built. {@link #onPlayerSpawned} follows every spawn of the
 * player, which comes after the set-up.
 */
public interface LevelSceneContext {
    default void setUp() {
    }

    default void onPlayerSpawned(final Player player) {
    }

    default void tick() {
    }

    default void tickGameplay() {
    }

    default void update() {
    }

    default void tearDown() {
    }

    default boolean isHaltingGameplay() {
        return false;
    }
}
