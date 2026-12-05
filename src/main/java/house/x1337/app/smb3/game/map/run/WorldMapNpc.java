package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;

/** An NPC placed on the map's Active Map Objects layer, with the stamp it shows. */
public record WorldMapNpc(EnemyPlacement placement, EnemyStamp stamp) {
    public Coordinates cell() {
        return placement.rendererCell();
    }
}
