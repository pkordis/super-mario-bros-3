package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.PlayerIdentityType;

/** The small circled initial the map shows in the player's place while it runs its sequence after a clear. */
public record WorldMapBadge(PlayerIdentityType player) {
    private static final String PATH = "sprites/map/badge/%s.png";

    public String path() {
        return PATH.formatted(player.name().substring(0, 1).toLowerCase());
    }
}
