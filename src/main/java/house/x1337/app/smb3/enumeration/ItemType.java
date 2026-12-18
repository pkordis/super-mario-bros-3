package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.util.EnumValuesMatcher;
import lombok.Getter;

import java.util.List;

/**
 * An item the player can be given. Its contexts say where it is used: {@link GameContext#LEVEL_SCENE} for an item a
 * block or an object hands out in a level, {@link GameContext#WORLD_MAP} for one the inventory can hold.
 * {@code filledSilhouette} says whether its silhouette in the inventory keeps its body colour as black, as for the Super
 * Mushroom's cap, or only its black outline (see {@link InventoryItemLook#SILHOUETTE}). A power-up item has the
 * {@code powerUp} it gives when used from the inventory on the map and the {@code useSound} it plays; any other item
 * has neither.
 */
@Getter
@GameEnum
public enum ItemType implements EnumValuesMatcher<ItemType> {
    ANCHOR,
    COIN,
    FIRE_FLOWER,
    FROG_SUIT,
    HAMMER,
    HAMMER_SUIT,
    LAKITU_CLOUD,
    MAGIC_BALL,
    MUSIC_BOX,
    ONE_UP_MUSHROOM,
    POWER_WING,
    STARMAN,
    SUPER_LEAF,
    SUPER_MUSHROOM,
    SWITCH_BLOCK,
    TANOOKI_SUIT,
    WARP_WHISTLE;

    private String label;
    private List<GameContext> context;
    private boolean filledSilhouette;
    private PlayerMode powerUp;
    private SoundEffect useSound;

    public boolean belongsTo(final GameContext gameContext) {
        return context.contains(gameContext);
    }

    public boolean isPowerUp() {
        return powerUp != null;
    }
}
