package house.x1337.app.smb3.game.object.level.reward;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.shader.VarType;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.block.motion.BrickBlockMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.placement.EnemySpawner;
import house.x1337.app.smb3.game.object.level.reward.animation.CoinAnimator;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.texture.image.ColorSpace.sRGB;
import static com.jme3.util.BufferUtils.createByteBuffer;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.COIN;
import static house.x1337.app.smb3.enumeration.SoundEffect.ONE_UP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CoinPowerSwitchSubstitutionTest {
    private static final int COLUMNS = 8;
    private static final int ROWS = 8;
    private static final Coordinates COIN_OFFSET = of(2, 3);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private PowerSwitchTimeWindow powerSwitchTimeWindow;
    private CoinAnimator coinAnimator;
    private BrickBlockMotionManager brickBlockMotionManager;
    private GameEngine gameEngine;
    private StaticEnvironmentCollisionGrid collisionGrid;

    @BeforeEach
    void prepare() {
        powerSwitchTimeWindow = new PowerSwitchTimeWindow();
        coinAnimator = mock(CoinAnimator.class);
        brickBlockMotionManager = mock(BrickBlockMotionManager.class);
        collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
        // A substituted coin is painted into the interactive-objects layer, which is the layer whose baked
        // texture smashBrick has to erase.
        when(collisionGrid.getSourceLayerAt(COIN_OFFSET)).thenReturn(LevelSceneLayerType.INTERACTIVE_OBJECTS);
        gameEngine = gameEngineMock();

        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(mock(SoundPlayer.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PowerSwitchTimeWindow.class))
            .thenReturn(powerSwitchTimeWindow);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(CoinAnimator.class))
            .thenReturn(coinAnimator);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(BrickBlockMotionManager.class))
            .thenReturn(brickBlockMotionManager);
        // Reward resolves its point value through a prototype bean the first time it is asked.
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(Reward.Data.class))
            .thenReturn(new Reward.Data());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A coin is pass-through normally and solid while the P-Switch window is open")
    void coinBecomesSolidForTheWindow() {
        // Prepare
        final Coin coin = newCoin();

        // Execute & Verify
        assertFalse(coin.isCollidable(), "a coin is walked through");

        powerSwitchTimeWindow.activate();
        assertTrue(coin.isCollidable(), "a substituted coin reads as a solid brick");

        powerSwitchTimeWindow.reset();
        assertFalse(coin.isCollidable(), "the level grid is never rewritten, so the coin returns as-is");
    }

    @Test
    @DisplayName("A substituted coin is not collected on contact")
    void substitutedCoinIsNotCollectable() {
        // Prepare
        final Coin coin = newCoin();
        final LevelScenePlayer player = playerMock(true);
        powerSwitchTimeWindow.activate();

        // Execute
        coin.onCollisionWith(player);

        // Verify
        assertFalse(coin.isCollected(), "the coin pickup no longer applies to it");
        verifyNoInteractions(coinAnimator);
    }

    @Test
    @DisplayName("Small Mario hitting a substituted coin from below bounces it, leaving it intact")
    void smallPlayerBouncesSubstitutedCoin() {
        // Prepare
        final Coin coin = newCoin();
        final LevelScenePlayer player = playerMock(false);
        powerSwitchTimeWindow.activate();

        // Execute
        coin.onCollisionFromBelow(player);

        // Verify
        verify(brickBlockMotionManager).spawnBounce(gameEngine, COIN_OFFSET, ColorVariant.DEFAULT, coinAnimator);
        verify(brickBlockMotionManager, never()).spawnBreak(any(), any(), any());
        assertTrue(coin.isCollidable(), "a bounced brick stays solid");
    }

    @Test
    @DisplayName("Large Mario hitting a substituted coin from below smashes it away for good")
    void largePlayerSmashesSubstitutedCoin() {
        // Prepare
        final Coin coin = newCoin();
        final PlayerData playerData = new PlayerData();
        final LevelScenePlayer player = playerMock(true, playerData);
        powerSwitchTimeWindow.activate();

        // Execute
        coin.onCollisionFromBelow(player);

        // Verify
        verify(brickBlockMotionManager).spawnBreak(gameEngine, COIN_OFFSET, ColorVariant.DEFAULT);
        verify(coinAnimator).unregisterAt(COIN_OFFSET);
        verify(collisionGrid).removeLevelObjectAt(COIN_OFFSET);
        // Smashing a brick scores 10 points.
        assertEquals(10, playerData.getScore());

        // The smash writes the background tile into the level's own tile map, so the coin does
        // not return when the window closes.
        powerSwitchTimeWindow.reset();
        assertTrue(coin.isCollected());
        assertFalse(coin.isCollidable());
    }

    @Test
    @DisplayName("Large Mario smashing a substituted coin plays the breaking sound once")
    void smashingPlaysTheBreakingSound() {
        // Prepare
        final Coin coin = newCoin();
        final LevelScenePlayer player = playerMock(true);
        powerSwitchTimeWindow.activate();

        // Execute
        coin.onCollisionFromBelow(player);

        // Verify
        verify(coin.getSoundPlayer(), times(1)).play(BREAKING_BLOCK);
    }

    @Test
    @DisplayName("Touching a coin plays the coin sound once, and touching it again plays nothing")
    void collectingACoinPlaysTheCoinSound() {
        // Prepare
        final Coin coin = newCoin();
        final LevelScenePlayer player = playerMock(false);

        // Execute
        coin.onCollisionWith(player);
        coin.onCollisionWith(player);

        // Verify
        verify(coin.getSoundPlayer(), times(1)).play(COIN);
        verify(coin.getSoundPlayer(), never()).play(ONE_UP);
    }

    @Test
    @DisplayName("The hundredth coin also plays the extra-life sound")
    void theHundredthCoinPlaysTheExtraLifeSound() {
        // Prepare
        final PlayerData playerData = new PlayerData();
        playerData.setCoins(99);
        final LevelScenePlayer player = playerMock(false, playerData);

        // Execute
        final Coin coin = newCoin();
        coin.onCollisionWith(player);

        // Verify
        verify(coin.getSoundPlayer(), times(1)).play(COIN);
        verify(coin.getSoundPlayer(), times(1)).play(ONE_UP);
        assertEquals(5, playerData.getLives());
    }

    @Test
    @DisplayName("Outside the window a coin ignores hits from below and the tail entirely")
    void unsubstitutedCoinIgnoresBrickHits() {
        // Prepare
        final Coin coin = newCoin();
        final LevelScenePlayer player = playerMock(true);

        // Execute
        coin.onCollisionFromBelow(player);
        coin.onTailAttack(player);

        // Verify
        verifyNoInteractions(brickBlockMotionManager);
        verifyNoInteractions(coinAnimator);
        assertFalse(coin.isCollected());
    }

    @Test
    @DisplayName("The tail smashes a substituted coin regardless of the player's size")
    void tailSmashesSubstitutedCoinWhenSmall() {
        // Prepare
        final Coin coin = newCoin();
        final LevelScenePlayer player = playerMock(false);
        powerSwitchTimeWindow.activate();

        // Execute
        coin.onTailAttack(player);

        // Verify - the tail breaks the brick before any suit check.
        verify(brickBlockMotionManager).spawnBreak(gameEngine, COIN_OFFSET, ColorVariant.DEFAULT);
        assertTrue(coin.isCollected());
    }

    @Test
    @DisplayName("A coin is collected anywhere on its tile, not only near its corner")
    void aCoinCoversItsWholeTile() {
        // Prepare
        final Coin coin = newCoin();

        // Execute
        final AxisAlignedBoundingBox bounds = coin.getBounds();

        // Verify
        assertThat(bounds).isEqualTo(new AxisAlignedBoundingBox(32, 48, 48, 64));
    }

    @Test
    @DisplayName("A player overlapping three coins in a row collects all three on the same tick")
    void threeCoinsInARowAreCollectedTogether() {
        // Prepare
        final List<Coin> coins = List.of(newCoin(of(2, 3)), newCoin(of(3, 3)), newCoin(of(4, 3)));
        final ActiveObjectGrid<ActiveLevelObject> grid = new ActiveObjectGrid<>(mock(EnemySpawner.class));
        coins.forEach(grid::insert);
        final LevelScenePlayer player = playerMock(true);
        when(player.getObjectCollisionBounds()).thenReturn(new AxisAlignedBoundingBox(46, 40, 66, 70));

        // Execute
        grid.resolveActiveObjectCollisions(List.of(player));

        // Verify
        assertThat(coins).allMatch(Coin::isCollected);
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private Coin newCoin() {
        return newCoin(COIN_OFFSET);
    }

    private Coin newCoin(final Coordinates offset) {
        final ImageResource imageResource = mock(ImageResource.class);
        when(imageResource.getDimensions()).thenReturn(new DimensionsPixels(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE));

        final Coin coin = new Coin(gameEngine, imageResource, offset);
        coin.init();
        return coin;
    }

    private GameEngine gameEngineMock() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));

        // Built up front: stubbing one mock inside another's thenReturn(...) argument leaves Mockito with
        // an unfinished stubbing.
        final Geometry bakedLayerGeometry = bakedLayerGeometry();

        final GameEngine engine = mock(GameEngine.class);
        when(engine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        when(engine.getLevelScene()).thenReturn(levelScene);
        when(engine.getCollisionGrid()).thenReturn(collisionGrid);
        when(engine.getLayerGeometry(INTERACTIVE_OBJECTS)).thenReturn(bakedLayerGeometry);
        return engine;
    }

    /**
     * A jme3 geometry whose material exposes a "ColorMap" texture backed by a real, level-sized byte
     * buffer, so {@code eraseFromBakedTexture} writes into it for real instead of being stubbed out.
     * Everything below the material is a genuine object because {@code Image.getData} and
     * {@code MatParamTexture.getTextureValue} cannot be intercepted.
     */
    private Geometry bakedLayerGeometry() {
        final int width = COLUMNS * TILE_SPRITE_SIZE;
        final int height = ROWS * TILE_SPRITE_SIZE;
        final Image image = new Image(
            RGBA8,
            width,
            height,
            createByteBuffer(width * height * 4),
            sRGB
        );
        final MatParamTexture textureParam = new MatParamTexture(
            VarType.Texture2D,
            "ColorMap",
            new Texture2D(image),
            sRGB
        );

        final Material material = mock(Material.class);
        when(material.getTextureParam(anyString())).thenReturn(textureParam);

        final Geometry geometry = mock(Geometry.class);
        when(geometry.getMaterial()).thenReturn(material);
        return geometry;
    }

    private LevelScenePlayer playerMock(final boolean large) {
        return playerMock(large, new PlayerData());
    }

    private LevelScenePlayer playerMock(
        final boolean large,
        final PlayerData playerData
    ) {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.isLarge()).thenReturn(large);
        when(player.getPlayerData()).thenReturn(playerData);
        when(player.getCollisionGrid()).thenReturn(collisionGrid);
        return player;
    }
}
