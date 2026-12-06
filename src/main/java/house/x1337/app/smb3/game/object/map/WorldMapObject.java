package house.x1337.app.smb3.game.object.map;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.game.object.AnimatableSingleTiledObject;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Value;

@Value
public class WorldMapObject implements AnimatableSingleTiledObject {
    Coordinates offset;
    WorldMapObjectTypeSingleTiled type;
    WorldMapLayerType layer;
}
