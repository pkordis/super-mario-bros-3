package house.x1337.app.smb3.game.level.toadhouse;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer;
import house.x1337.app.smb3.game.level.scene.BakedLayerEraser;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.event.LevelCompleted;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PLATFORM;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.HUD_WIDTH;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.TOP_Y;
import static house.x1337.app.smb3.game.level.toadhouse.InventoryItemFlightOverlayState.SCREEN_WIDTH;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;

/**
 * A Toad House in the running scene: a press of the run key in front of a chest opens it, shows its lid open, and the
 * award flies from the chest to its slot in the inventory. The level ends, cleared, when the visit is over.
 */
@Getter
@RequiredArgsConstructor
public final class ToadHouseVisit implements GameRenderer {
    static final String OPENED_TOP = "sprites/object/chest/opened_top.png";
    static final double PLAYER_PROBE_X = 8;
    static final double PLAYER_PROBE_Y = 24;
    static final double LANDING_Y = GAME_TILES_Y * TILE_SPRITE_SIZE + TOP_Y;

    private final GameEngine gameEngine;
    private final ToadHouse toadHouse;
    private Geometry openedTop;
    private boolean runHeld = true;
    private boolean ended;

    public boolean isHaltingGameplay() {
        return toadHouse.isOpened();
    }

    /** One frame, halted or not: a fresh press of the run key opens the chest in front of the player. */
    public void tick() {
        final LevelScenePlayer player = gameEngine.getAllPlayers().isEmpty()
            || !(gameEngine.getAllPlayers().getFirst() instanceof final LevelScenePlayer levelPlayer)
            ? null
            : levelPlayer;
        final boolean runActive = player != null && player.getInputHandler().isActive(HANDLER_RUN);
        final boolean pressed = runActive && !runHeld;
        runHeld = runActive;
        if (pressed && !gameEngine.isGameplayHalted()) {
            final PlayerPosition position = player.getPosition();
            toadHouse.open(position.getX() + PLAYER_PROBE_X, position.getY() + PLAYER_PROBE_Y)
                .ifPresent(this::showOpened);
        }
        toadHouse.tick(this::plan);
        if (toadHouse.isOver() && !ended) {
            ended = true;
            gameEngine.publish(new LevelCompleted(gameEngine.getPlayerData().getIdentity().getType()));
        }
    }

    public void detach() {
        if (openedTop != null) {
            openedTop.removeFromParent();
        }
    }

    /** The award leaves from the middle of the chest's top and lands on the slot of {@code column} in the bar. */
    InventoryItemFlight plan(
        final ToadHouseChest chest,
        final int column
    ) {
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        final double slotX = HeadsUpDisplayRenderer.FIRST_ITEM_X + column * HeadsUpDisplayRenderer.ITEM_SPACING;
        return new InventoryItemFlight(
            chest.left() + (ToadHouseChest.SIZE_PIXELS - TILE_SPRITE_SIZE) / 2.0 - screen.left(),
            chest.top() - screen.top(),
            slotX * SCREEN_WIDTH / HUD_WIDTH,
            LANDING_Y
        );
    }

    private void showOpened(final ToadHouseChest chest) {
        getBean(SoundPlayer.class).play(INVENTORY_FLIP);
        final LevelScene levelScene = gameEngine.getLevelScene();
        eraseClosedTop(chest, levelScene.getDimensions());
        openedTop = fromTexture(
            gameEngine.getAssetManager(),
            loadTexture(gameEngine.getAssetManager(), OPENED_TOP),
            new Dimensions("OpenedChest", 2f, 1f)
        );
        WorldOffset.of(
            chest.column(),
            levelScene.getDimensions().rows() - chest.row() - 1f,
            Z_DEPTH_PLATFORM
        ).applyTo(openedTop, gameEngine.getScreenPixelGrid());
        gameEngine.getRootNode().attachChild(openedTop);
    }

    /** The closed lid leaves the chest layer, so what the open lid leaves transparent shows the layers behind it. */
    private void eraseClosedTop(
        final ToadHouseChest chest,
        final LevelSceneDimensions dimensions
    ) {
        new BakedLayerEraser().erase(
            gameEngine.getRootNode().getChild(INTERACTIVE_OBJECTS.getLayerName()),
            dimensions,
            (int) chest.left(),
            (int) chest.top(),
            ToadHouseChest.SIZE_PIXELS,
            TILE_SPRITE_SIZE
        );
    }
}
