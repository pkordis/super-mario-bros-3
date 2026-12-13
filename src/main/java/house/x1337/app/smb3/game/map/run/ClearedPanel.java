package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.PlayerIdentityType;

import java.util.Locale;

/**
 * The picture a cleared Level tile turns into, in the tile's colour: the initial of the player who cleared it, or
 * rubble for a fortress.
 */
public record ClearedPanel(PlayerIdentityType clearer, ClearedPanelColour colour, boolean rubble) {
    private static final String PATH = "sprites/map/level/cleared/%s%s.png";

    public ClearedPanel(final PlayerIdentityType clearer) {
        this(clearer, ClearedPanelColour.PANEL, false);
    }

    public String path() {
        final String name = rubble ? "rubble" : clearer.name().substring(0, 1).toLowerCase(Locale.ROOT);
        return PATH.formatted(colour.getFolder(), name);
    }
}
