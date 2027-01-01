package house.x1337.app.smb3.game.level.hammerbro;

import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.level.LevelSceneContext;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.brother.base.ThrowingBrotherFamilyEnemy;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.event.LevelCompletedEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_POOF;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.model.game.Coordinates.of;

/**
 * The scene a Hammer Bro Level enters: the battle's end ({@link HammerBroBattle}), with its treasure boxes drawn over
 * the scene. See kb/hammer-bro-battle.md.
 */
@Slf4j
@Getter
@RequiredArgsConstructor
public final class HammerBroLevelScene implements LevelSceneContext, TreasureBoxSurroundings, GameRenderer {
    static final String BOX_SPRITE = "sprites/object/treasure_box/0/treasure_box.png";

    private final GameEngine gameEngine;
    private final Map<TreasureBox, Geometry> sprites = new HashMap<>();
    private final Map<ItemType, Texture> itemTextures = new EnumMap<>(ItemType.class);

    private HammerBroBattle battle;
    private Texture boxTexture;

    @Override
    public void setUp() {
        final List<TreasureBoxMarker> markers = findMarkers();
        battle = new HammerBroBattle(
            () -> gameEngine.getActiveObjectGrid().countUnbeatenPlacedEnemies(ThrowingBrotherFamilyEnemy.class),
            () -> gameEngine.getActiveObjectGrid().countActivePlacedEnemies(ThrowingBrotherFamilyEnemy.class),
            () -> markers.stream()
                .map(marker -> new TreasureBox(marker.getOffset(), marker.findReward().orElse(null)))
                .toList(),
            this,
            this::complete
        );
    }

    @Override
    public void tickGameplay() {
        if (battle != null) {
            battle.tick();
        }
    }

    @Override
    public void update() {
        if (battle == null) {
            return;
        }
        for (final TreasureBox box : battle.getBoxes()) {
            final Geometry sprite = sprites.computeIfAbsent(box, this::buildSprite);
            sprite.setCullHint(box.isVisible() ? CullHint.Inherit : CullHint.Always);
            if (box.isShowingTheItem()) {
                box.findReward().map(this::itemTexture).ifPresent(texture -> applyTexture(sprite, texture));
            }
            final int rows = gameEngine.getLevelScene().getDimensions().rows();
            WorldOffset.of(
                (float) (box.getPosition().x() / TILE_SPRITE_SIZE),
                rows - (float) ((box.getPosition().y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE),
                Z_DEPTH_ENEMY
            ).applyTo(sprite, gameEngine.getScreenPixelGrid());
        }
    }

    @Override
    public void tearDown() {
        sprites.values().forEach(Geometry::removeFromParent);
        sprites.clear();
        battle = null;
    }

    @Override
    public boolean isGroundAt(final Coordinates cell) {
        return gameEngine.getCollisionGrid().isGroundSolidTile(cell);
    }

    @Override
    public Optional<LevelScenePlayer> findPlayerTouching(final AxisAlignedBoundingBox bounds) {
        return gameEngine.getAllPlayers().stream()
            .filter(LevelScenePlayer.class::isInstance)
            .map(LevelScenePlayer.class::cast)
            .filter(player -> player.getObjectCollisionBounds().intersects(bounds))
            .findFirst();
    }

    @Override
    public void puffAt(final PixelPosition topLeft) {
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        getBean(PoofMotionManager.class).spawnStruckProjectilePuff(
            gameEngine,
            WorldOffset.of(
                (float) (topLeft.x() / TILE_SPRITE_SIZE),
                rows - (float) ((topLeft.y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE),
                Z_DEPTH_POOF
            )
        );
    }

    @Override
    public void play(final SoundEffect sound) {
        gameEngine.getSoundPlayer().play(sound);
    }

    @Override
    public void stopTheClock() {
        gameEngine.getPlayerData().getPlayerTimer().pause();
    }

    /** The item goes into the inventory when it is one the inventory holds; any other gives nothing. */
    @Override
    public void grant(final ItemType reward) {
        if (!getBean(InventoryItemService.class).isOnboarded(reward)) {
            log.warn("A treasure box's reward {} is not an inventory item; nothing given.", reward);
            return;
        }
        gameEngine.getPlayerData().getInventory().add(reward);
    }

    @Override
    public void mirrorBoxSpawnsIfNeeded(final List<TreasureBox> boxes) {
        final AxisAlignedBoundingBox viewport = gameEngine.getCameraState().getActiveObjectRegion(0);
        final double viewportLeft = viewport.left();
        final double viewportWidth = viewport.right() - viewport.left();

        // Find closest player position
        final double playerX = gameEngine.getAllPlayers().stream()
            .filter(LevelScenePlayer.class::isInstance)
            .map(LevelScenePlayer.class::cast)
            .findFirst()
            .map(player -> player.getPosition().getX())
            .orElse(viewportLeft + viewportWidth / 2);

        boxes.forEach(box -> box.mirrorIfNeeded(viewportLeft, viewportWidth, playerX));
    }

    private void complete(final LevelScenePlayer collector) {
        final PlayerData playerData = collector.getPlayerData();
        final PlayerIdentity identity = playerData.getIdentity();
        gameEngine.publish(new LevelCompletedEvent(identity == null ? null : identity.getType()));
    }

    private List<TreasureBoxMarker> findMarkers() {
        final StaticEnvironmentCollisionGrid grid = gameEngine.getCollisionGrid();
        final LevelSceneDimensions dimensions = gameEngine.getLevelScene().getDimensions();
        final List<TreasureBoxMarker> markers = new ArrayList<>();
        for (int row = 0; row < dimensions.rows(); row++) {
            for (int column = 0; column < dimensions.columns(); column++) {
                final LevelObject object = grid.getLevelObjectAt(of(column, row));
                if (object instanceof final TreasureBoxMarker marker) {
                    markers.add(marker);
                }
            }
        }
        return markers;
    }

    private Geometry buildSprite(final TreasureBox box) {
        if (boxTexture == null) {
            boxTexture = loadTexture(gameEngine.getAssetManager(), BOX_SPRITE);
        }
        final Geometry sprite = fromTexture(
            gameEngine.getAssetManager(),
            boxTexture,
            new Dimensions("TreasureBox", 1f, 1f)
        );
        gameEngine.getRootNode().attachChild(sprite);
        return sprite;
    }

    private Texture itemTexture(final ItemType item) {
        return itemTextures.computeIfAbsent(item, key -> getBean(InventoryItemService.class)
            .findPicture(key)
            .map(pixels -> loadTexture(pixels, new DimensionsPixels(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE)))
            .orElse(boxTexture));
    }

    private void applyTexture(final Geometry sprite, final Texture texture) {
        sprite.getMaterial().setTexture("ColorMap", texture);
    }
}
