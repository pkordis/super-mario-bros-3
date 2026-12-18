package house.x1337.app.smb3.game.hud;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.HUD_WIDTH;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.TOP_Y;
import static house.x1337.app.smb3.game.hud.InventoryItemFlightOverlayState.SCREEN_WIDTH;

/**
 * Plans an item's flight, in screen pixels, onto the slot of a column of the inventory bar. {@link #PLAYFIELD_CENTRE_X}
 * and {@link #PLAYFIELD_CENTRE_Y} place a 16 x 16 item in the middle of the playfield above the bar.
 */
public final class InventoryItemFlightPlanner {
    public static final double LANDING_Y = GAME_TILES_Y * TILE_SPRITE_SIZE + TOP_Y;
    public static final double PLAYFIELD_CENTRE_X = (SCREEN_WIDTH - TILE_SPRITE_SIZE) / 2.0;
    public static final double PLAYFIELD_CENTRE_Y = (GAME_TILES_Y - 1) * TILE_SPRITE_SIZE / 2.0;

    public InventoryItemFlight toColumn(
        final double startX,
        final double startY,
        final int column
    ) {
        final double slotX = HeadsUpDisplayRenderer.FIRST_ITEM_X + column * HeadsUpDisplayRenderer.ITEM_SPACING;
        return new InventoryItemFlight(startX, startY, slotX * SCREEN_WIDTH / HUD_WIDTH, LANDING_Y);
    }
}
