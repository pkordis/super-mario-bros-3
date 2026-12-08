package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.PlayerIdentityType;

import java.util.Locale;

/** The picture a numbered Level panel turns into once cleared: the initial of the player who cleared it. */
public record ClearedPanel(PlayerIdentityType clearer) {
    private static final String PATH = "sprites/map/level/cleared/%s.png";

    public String path() {
        return PATH.formatted(clearer.name().substring(0, 1).toLowerCase(Locale.ROOT));
    }
}
