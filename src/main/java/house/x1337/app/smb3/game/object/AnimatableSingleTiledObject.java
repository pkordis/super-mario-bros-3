package house.x1337.app.smb3.game.object;

import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;

public interface AnimatableSingleTiledObject {
    Coordinates getOffset();

    /** @return the look the object's animator paints it in */
    default ColorVariant getColorVariant() {
        return ColorVariant.DEFAULT;
    }
}
