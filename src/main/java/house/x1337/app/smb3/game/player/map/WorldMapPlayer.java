package house.x1337.app.smb3.game.player.map;

import com.jme3.asset.AssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.hud.InventoryAward;
import house.x1337.app.smb3.game.hud.InventoryItemFlightPlanner;
import house.x1337.app.smb3.game.hud.InventoryPanel;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.run.WorldMapClearEffect;
import house.x1337.app.smb3.game.map.run.WorldMapDirection;
import house.x1337.app.smb3.game.map.run.WorldMapPad;
import house.x1337.app.smb3.game.map.run.WorldMapPoofSprite;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.map.run.WorldMapScene;
import house.x1337.app.smb3.game.map.run.WorldMapScreen;
import house.x1337.app.smb3.game.map.run.WorldMapWalk;
import house.x1337.app.smb3.game.player.Inventory;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.event.WorldMapLevelCompletionRequestedEvent;
import house.x1337.app.smb3.model.event.WorldMapLevelEntryRequestedEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_STEP_BETWEEN_LAYERS;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;
import static house.x1337.app.smb3.enumeration.SoundEffect.MOVE_CURSOR;
import static house.x1337.app.smb3.game.hud.InventoryItemFlightPlanner.PLAYFIELD_CENTRE_X;
import static house.x1337.app.smb3.game.hud.InventoryItemFlightPlanner.PLAYFIELD_CENTRE_Y;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.DOWN;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.LEFT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.UP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_DOWN;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_GRANT_FIRE_FLOWER;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_GRANT_SUPER_LEAF;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_GRANT_SUPER_MUSHROOM;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEFT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEVEL_COMPLETE;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RIGHT;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_UP;

/**
 * The player on a world map: walks the run's paths with the D-pad, asks to enter the Level under it on an A press,
 * and asks to fight a brother on meeting him. While the world intro plays (the player is not drawn) or the map runs its
 * sequence after a level, the player waits, drawn meanwhile as a badge on the right half of the cell, hidden while a
 * flipping panel's card covers it. A large player's sprite is two cells high, standing on the
 * cell walked, and is drawn over the map's frame, which never cuts it. The run key flips the inventory over while the
 * player stands (kb/inventory.md, "On the map"), and the jump key uses the selected power-up: the player takes it at
 * once, under a puff of smoke, and the inventory then flips shut. The level-complete build key asks to clear the
 * uncleared Level under the standing player without playing it, and the grant build keys award an item, which flies
 * from the middle of the playfield into the inventory (kb/inventory.md, "Granting an item").
 */
@Getter
@Prototype
@RequiredArgsConstructor
public class WorldMapPlayer implements Player, GameRenderer, GameEngineAware {
    static final int FRAME_TICKS = 8;
    static final float PLAYER_Z = WorldMapScreen.FRAME_Z + Z_STEP_BETWEEN_LAYERS;
    static final String NODE_NAME = "MapPlayerNode";
    static final String BADGE_NAME = "MapPlayerBadge";
    static final String PUFF_NAME = "MapPlayerPuff";
    static final int GRANT_FLASH_FRAMES = 64;
    static final String SPRITE_PATH = "sprites/player/mario/map/%s/frame_%d.png";
    static final Map<WorldMapDirection, String> DIRECTION_KEYS = Map.of(
        RIGHT, HANDLER_RIGHT,
        LEFT, HANDLER_LEFT,
        DOWN, HANDLER_DOWN,
        UP, HANDLER_UP
    );
    static final Map<String, ItemType> GRANT_KEYS = Map.of(
        HANDLER_GRANT_SUPER_MUSHROOM, SUPER_MUSHROOM,
        HANDLER_GRANT_FIRE_FLOWER, FIRE_FLOWER,
        HANDLER_GRANT_SUPER_LEAF, SUPER_LEAF
    );

    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private final PlayerPosition position = new PlayerPosition();
    private final Node node = new Node(NODE_NAME);
    private final Node cameraTarget = new Node("MapCameraTarget");
    private final GameEngine gameEngine;
    private final WorldMapRun worldMapRun;
    private final InventoryItemFlightPlanner flightPlanner = new InventoryItemFlightPlanner();

    private Geometry badge;
    private Geometry puff;
    private Texture[] puffFrames;
    private WorldMapPowerUpPoof powerUpPoof;
    private InventoryAward grant;
    private int ticksSinceGrantLanded;
    private Geometry sprite;
    private Level brotherLevelMet;
    private PlayerInputHandler inputHandler;
    private PlayerMode mode = SHRUNK;
    private Texture[] frames;
    private int ticks;

    @Override
    public void renderPlayer() {
        inputHandler = getBean(PlayerInputHandler.class, gameEngine);
        final AssetManager assetManager = gameEngine.getAssetManager();
        showMode(assetManager);
        puffFrames = new Texture[WorldMapPoofSprite.FRAMES];
        for (int frame = 0; frame < WorldMapPoofSprite.FRAMES; frame++) {
            puffFrames[frame] = loadTexture(assetManager, WorldMapPoofSprite.FRAME_PATH.formatted(frame));
        }
        puff = fromTexture(assetManager, puffFrames[0], new Dimensions(PUFF_NAME, 2, 2));
        puff.setLocalTranslation(-TILE_SIZE_GAME_UNITS / 2, -TILE_SIZE_GAME_UNITS / 2, Z_STEP_BETWEEN_LAYERS);
        puff.setCullHint(CullHint.Always);
        node.attachChild(puff);
        worldMapRun.findBadge(gameEngine.getPlayerData().getIdentity().getType()).ifPresent(found -> {
            badge = fromTexture(
                assetManager, loadTexture(assetManager, found.path()), Dimensions.halfTileWidth(BADGE_NAME));
            badge.setLocalTranslation(TILE_SIZE_GAME_UNITS / 2, 0, 0);
            node.attachChild(badge);
        });
        final Spatial map = gameEngine.getRootNode().getChild(WorldMapScene.NODE_NAME);
        (map instanceof final Node mapNode ? mapNode : gameEngine.getRootNode()).attachChild(node);
        updateVisualPosition();
    }

    @Override
    public void setMode(final PlayerMode playerMode) {
        mode = playerMode;
    }

    private void showMode(final AssetManager assetManager) {
        if (sprite != null) {
            sprite.removeFromParent();
        }
        final String folder = mode.name().toLowerCase(Locale.ROOT);
        frames = new Texture[] {
            loadTexture(assetManager, SPRITE_PATH.formatted(folder, 0)),
            loadTexture(assetManager, SPRITE_PATH.formatted(folder, 1))
        };
        sprite = fromTexture(assetManager, frames[0], new Dimensions(NODE_NAME, 1, mode.isLarge() ? 2 : 1));
        node.attachChild(sprite);
    }

    @Override
    public void updateFrame() {
        ticks++;
        if (gameEngine.getFadingEngine().isHaltingGameplay()) {
            return;
        }
        if (runInventorySequence() || handleInventory()) {
            updateVisualPosition();
            return;
        }
        final WorldMapPad pad = readPad();
        final boolean enterPressed = inputHandler.consumePress(HANDLER_JUMP);
        final boolean completePressed = inputHandler.consumePress(HANDLER_LEVEL_COMPLETE);
        if (!worldMapRun.holdsThePlayer()) {
            walk(pad, enterPressed, completePressed);
        }
        updateVisualPosition();
    }

    /**
     * The run key flips the inventory open or shut while the player stands; while it shows, up and down change banks,
     * left and right move the selection, and the player does not move.
     *
     * @return whether the inventory shows, so the player stays put
     */
    private boolean handleInventory() {
        final InventoryPanel panel = gameEngine.getInventoryPanel();
        final boolean flipPressed = inputHandler.consumePress(HANDLER_RUN);
        if (flipPressed && !worldMapRun.holdsThePlayer() && !worldMapRun.getWalk().isMoving() && panel.toggle()) {
            getSoundPlayer().play(INVENTORY_FLIP);
        }
        if (!panel.isShowing()) {
            return false;
        }
        final Inventory inventory = gameEngine.getPlayerData().getInventory();
        if (inputHandler.consumePress(HANDLER_DOWN) && panel.changeBank(1, inventory)) {
            getSoundPlayer().play(MOVE_CURSOR);
        }
        if (inputHandler.consumePress(HANDLER_UP) && panel.changeBank(-1, inventory)) {
            getSoundPlayer().play(MOVE_CURSOR);
        }
        if (inputHandler.consumePress(HANDLER_RIGHT) && panel.moveSelection(1, inventory)) {
            getSoundPlayer().play(MOVE_CURSOR);
        }
        if (inputHandler.consumePress(HANDLER_LEFT) && panel.moveSelection(-1, inventory)) {
            getSoundPlayer().play(MOVE_CURSOR);
        }
        if (inputHandler.consumePress(HANDLER_JUMP)) {
            useSelectedItem(panel, inventory);
        }
        useUpPresses();
        return true;
    }

    /**
     * Runs the puff of a power-up being used, or an item being granted, through to the inventory flipping shut; the
     * player meanwhile does nothing. Otherwise a grant key, pressed while the player stands free with the inventory
     * shut, starts a grant.
     *
     * @return whether a sequence runs, so the player stays put
     */
    private boolean runInventorySequence() {
        final InventoryPanel panel = gameEngine.getInventoryPanel();
        if (powerUpPoof == null && grant == null) {
            findGrantPressed()
                .filter(item -> !worldMapRun.holdsThePlayer() && !worldMapRun.getWalk().isMoving())
                .filter(item -> !panel.isShowing() && getBean(InventoryItemService.class).isOnboarded(item))
                .ifPresent(item -> beginGrant(item, panel));
            return grant != null;
        }
        if (powerUpPoof != null) {
            powerUpPoof.tick();
            if (powerUpPoof.isOver()) {
                panel.close();
                powerUpPoof = null;
            }
        } else {
            tickGrant(panel);
        }
        useUpPresses();
        return true;
    }

    private void useSelectedItem(
        final InventoryPanel panel,
        final Inventory inventory
    ) {
        final int slot = panel.getSelectedSlot();
        final ItemType item = panel.isFullyOpen() && slot >= 0 ? inventory.get(slot) : null;
        if (item == null || !item.isPowerUp()) {
            return;
        }
        getSoundPlayer().play(item.getUseSound());
        worldMapRun.takePowerUp(item.getPowerUp());
        mode = item.getPowerUp();
        if (sprite != null) {
            showMode(gameEngine.getAssetManager());
        }
        inventory.remove(slot);
        panel.showItemUsed(inventory);
        powerUpPoof = new WorldMapPowerUpPoof();
    }

    private Optional<ItemType> findGrantPressed() {
        final List<String> pressed = GRANT_KEYS.keySet().stream().filter(inputHandler::consumePress).toList();
        return pressed.isEmpty() ? Optional.empty() : Optional.of(GRANT_KEYS.get(pressed.getFirst()));
    }

    private void beginGrant(
        final ItemType item,
        final InventoryPanel panel
    ) {
        final Inventory inventory = gameEngine.getPlayerData().getInventory();
        grant = new InventoryAward(item, inventory.nextSlot(), inventory, panel);
        grant.begin();
        ticksSinceGrantLanded = 0;
        gameEngine.setInventoryAward(grant);
        getSoundPlayer().play(INVENTORY_FLIP);
    }

    private void tickGrant(final InventoryPanel panel) {
        grant.tick(column -> flightPlanner.toColumn(PLAYFIELD_CENTRE_X, PLAYFIELD_CENTRE_Y, column));
        if (grant.isLanded() && ticksSinceGrantLanded++ >= GRANT_FLASH_FRAMES) {
            panel.close();
            gameEngine.setInventoryAward(null);
            grant = null;
        }
    }

    private void useUpPresses() {
        DIRECTION_KEYS.values().forEach(inputHandler::consumePress);
        GRANT_KEYS.keySet().forEach(inputHandler::consumePress);
        inputHandler.consumePress(HANDLER_JUMP);
        inputHandler.consumePress(HANDLER_RUN);
        inputHandler.consumePress(HANDLER_LEVEL_COMPLETE);
    }

    private void walk(
        final WorldMapPad pad,
        final boolean enterPressed,
        final boolean completePressed
    ) {
        final WorldMapWalk walk = worldMapRun.getWalk();
        walk.tick(pad, worldMapRun).ifPresent(getSoundPlayer()::play);
        if (enterPressed && !walk.isMoving()) {
            worldMapRun.findLevelAt(walk.cell())
                .filter(level -> !worldMapRun.isCleared(level))
                .ifPresent(level -> gameEngine.publish(new WorldMapLevelEntryRequestedEvent(level)));
        }
        if (completePressed && !walk.isMoving()) {
            worldMapRun.findLevelAt(walk.cell())
                .filter(level -> !worldMapRun.isCleared(level))
                .ifPresent(level -> gameEngine.publish(new WorldMapLevelCompletionRequestedEvent(level)));
        }
        worldMapRun.findBrotherLevelMet()
            .ifPresentOrElse(
                level -> {
                    if (!level.equals(brotherLevelMet)) {
                        gameEngine.publish(new WorldMapLevelEntryRequestedEvent(level));
                    }
                    brotherLevelMet = level;
                },
                () -> brotherLevelMet = null
            );
    }

    @Override
    public void updateVisualPosition() {
        final ScreenPixelGrid screenPixelGrid = getScreenPixelGrid();
        final Coordinates walk = worldMapRun.getWalk().getCoordinates();
        final int rows = worldMapRun.getWorldMap().getDimensions().rows();
        final float x = (float) walk.x() / TILE_SPRITE_SIZE;
        final float y = rows - (float) (walk.y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE;
        position.setX(walk.x());
        position.setY(walk.y());
        screenPixelGrid.place(node, x, y, PLAYER_Z);
        screenPixelGrid.place(cameraTarget, x + 0.5f, y + 0.5f, 0);
        if (sprite != null) {
            sprite.getMaterial().setTexture("ColorMap", frames[(ticks / FRAME_TICKS) % 2]);
            final boolean badgeShown = worldMapRun.showsTheBadge();
            sprite.setCullHint(worldMapRun.getIntro().isUnderway() || badgeShown ? CullHint.Always : CullHint.Inherit);
            if (puff != null) {
                puff.setCullHint(powerUpPoof == null ? CullHint.Always : CullHint.Inherit);
                if (powerUpPoof != null) {
                    puff.getMaterial().setTexture("ColorMap", puffFrames[powerUpPoof.getFrame()]);
                }
            }
            if (badge != null) {
                final boolean covered = worldMapRun.getClearEffect()
                    .filter(WorldMapClearEffect::coversTheBadge)
                    .isPresent();
                badge.setCullHint(badgeShown && !covered ? CullHint.Inherit : CullHint.Always);
            }
        }
    }

    @Override
    public void interpolateVisualPosition(final double alpha) {
        updateVisualPosition();
    }

    @Override
    public void updateInCameraState(final CameraState cameraState) {
        cameraState.setVerticalScrollProvider(null);
        cameraState.setHorizontalScrollProvider(null);
        cameraState.setHorizontalScroll(null);
        cameraState.setTarget(cameraTarget);
    }

    private WorldMapPad readPad() {
        final Set<WorldMapDirection> held = EnumSet.noneOf(WorldMapDirection.class);
        boolean pressed = false;
        for (final Map.Entry<WorldMapDirection, String> entry : DIRECTION_KEYS.entrySet()) {
            if (inputHandler.isActive(entry.getValue())) {
                held.add(entry.getKey());
            }
            if (inputHandler.consumePress(entry.getValue())) {
                pressed = true;
            }
        }
        return new WorldMapPad(held, pressed);
    }
}
