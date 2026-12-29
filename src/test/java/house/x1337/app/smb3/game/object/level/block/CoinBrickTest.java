package house.x1337.app.smb3.game.object.level.block;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.shader.VarType;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.block.animator.BrickBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.motion.BrickBlockMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.CoinRewardMotionManager;
import house.x1337.app.smb3.game.object.level.reward.SuperLeaf;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.service.LevelObjectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.texture.image.ColorSpace.sRGB;
import static com.jme3.util.BufferUtils.createByteBuffer;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.ItemType.COIN;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A brick whose reward is a coin gives one coin per hit. With {@code numberOfCoins} it stays a brick while coins are
 * left and its run lasts, and the hit that gives its last coin turns it into an empty block. See
 * {@code kb/coin-brick.md}.
 */
class CoinBrickTest {
    private static final int COLUMNS = 8;
    private static final int ROWS = 8;
    private static final Coordinates OFFSET = of(3, 4);
    private static final Coordinates OTHER_OFFSET = of(5, 4);

    private final CoinRewardMotionManager coinRewardMotionManager = mock(CoinRewardMotionManager.class);
    private final BrickBlockMotionManager brickBlockMotionManager = mock(BrickBlockMotionManager.class);
    private final BrickBlockAnimator brickBlockAnimator = mock(BrickBlockAnimator.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final MultiCoinRun multiCoinRun = new MultiCoinRun();
    private final SuperLeaf superLeaf = mock(SuperLeaf.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private GameEngine gameEngine;
    private PlayerData playerData;

    @BeforeEach
    void prepare() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        final Geometry bakedLayerGeometry = bakedLayerGeometry();
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS)).thenReturn(bakedLayerGeometry);
        when(coinRewardMotionManager.spawnCoinReward(any(), any(), any(), any(), anyInt()))
            .thenReturn(new CompletableFuture<>());
        when(brickBlockAnimator.getCurrentFramePixels(any())).thenReturn(new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE]);
        playerData = new PlayerData();

        final ImageResource emptyBlockImage = mock(ImageResource.class);
        when(emptyBlockImage.getRgbData()).thenReturn(new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE]);
        final EmptyBlock emptyBlock = mock(EmptyBlock.class);
        when(emptyBlock.getImageResource()).thenReturn(emptyBlockImage);
        when(levelObjectService.createEmptyBlock(any(), any(), any())).thenReturn(emptyBlock);

        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == CoinRewardMotionManager.class) {
                return coinRewardMotionManager;
            }
            if (type == BrickBlockMotionManager.class) {
                return brickBlockMotionManager;
            }
            if (type == BrickBlockAnimator.class) {
                return brickBlockAnimator;
            }
            if (type == LevelObjectService.class) {
                return levelObjectService;
            }
            if (type == MultiCoinRun.class) {
                return multiCoinRun;
            }
            if (type == SuperLeaf.class) {
                return superLeaf;
            }
            if (type == PowerSwitchTimeWindow.class) {
                return new PowerSwitchTimeWindow();
            }
            if (type == Reward.Data.class) {
                return new Reward.Data();
            }
            return mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A coin brick without numberOfCoins gives one coin and becomes an empty block")
    void aPlainCoinBrickGivesOneCoin() {
        // Prepare
        final Block brick = coinBrick(Map.of());

        // Execute
        brick.onCollisionFromBelow(player());

        // Verify
        assertThat(brick.getReward()).isEqualTo(COIN);
        assertThat(playerData.getCoins()).as("Coins").isEqualTo(1);
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
        verify(brickBlockMotionManager, never()).spawnBounce(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Hit ten times within its run, a ten-coin brick gives ten coins, bouncing as a brick for nine of them")
    void aTenCoinBrickGivesTenCoins() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 10));
        final LevelScenePlayer player = player();

        // Execute
        for (int hit = 1; hit <= 9; hit++) {
            brick.onCollisionFromBelow(player);
            tick(10);
        }
        final int coinsBeforeTheLast = playerData.getCoins();
        verify(levelObjectService, never()).createEmptyBlock(any(), any(), any());
        brick.onCollisionFromBelow(player);

        // Verify
        assertThat(coinsBeforeTheLast).as("Coins after nine hits").isEqualTo(9);
        assertThat(playerData.getCoins()).as("Coins after ten hits").isEqualTo(10);
        verify(brickBlockMotionManager, times(9)).spawnBounce(eq(gameEngine), eq(OFFSET), any(), any());
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
        verify(player, times(10)).bounceOffBumpedBlock();
    }

    @Test
    @DisplayName("A hit after the run is over gives one last coin and empties the brick, whatever coins are left")
    void aHitAfterTheRunGivesTheLastCoin() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 10));
        final LevelScenePlayer player = player();
        brick.onCollisionFromBelow(player);
        tick(MultiCoinRun.DURATION_TICKS);

        // Execute
        brick.onCollisionFromBelow(player);

        // Verify
        assertThat(playerData.getCoins()).as("Coins").isEqualTo(2);
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
    }

    @Test
    @DisplayName("A hit on the run's last tick still keeps the brick")
    void aHitOnTheLastTickKeepsTheBrick() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 10));
        final LevelScenePlayer player = player();
        brick.onCollisionFromBelow(player);
        tick(MultiCoinRun.DURATION_TICKS - 1);

        // Execute
        brick.onCollisionFromBelow(player);

        // Verify
        verify(levelObjectService, never()).createEmptyBlock(any(), any(), any());
        verify(brickBlockMotionManager, times(2)).spawnBounce(eq(gameEngine), eq(OFFSET), any(), any());
    }

    @Test
    @DisplayName("The run keeps counting while gameplay is halted")
    void theRunCountsWhileHalted() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 10));
        final LevelScenePlayer player = player();
        brick.onCollisionFromBelow(player);

        // Execute
        for (int tick = 0; tick < MultiCoinRun.DURATION_TICKS; tick++) {
            multiCoinRun.updateWhileHalted();
        }
        brick.onCollisionFromBelow(player);

        // Verify
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
    }

    @Test
    @DisplayName("Starting a second multi-coin brick ends the first brick's run, so its next hit is its last")
    void aSecondRunEndsTheFirst() {
        // Prepare
        final Block first = coinBrick(Map.of("numberOfCoins", 10));
        final Block second = coinBrick(OTHER_OFFSET, Map.of("numberOfCoins", 10));
        final LevelScenePlayer player = player();
        first.onCollisionFromBelow(player);
        second.onCollisionFromBelow(player);

        // Execute
        first.onCollisionFromBelow(player);

        // Verify
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
        verify(levelObjectService, never()).createEmptyBlock(gameEngine, OTHER_OFFSET, ColorVariant.DEFAULT);
        assertThat(multiCoinRun.isRunningFor(second)).as("The second brick's run").isTrue();
    }

    @Test
    @DisplayName("A hit while the brick is still bouncing from its last coin gives nothing")
    void aHitWhileBouncingGivesNothing() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 10));
        final LevelScenePlayer player = player();
        brick.onCollisionFromBelow(player);
        when(brickBlockMotionManager.isBlockBumpActiveAt(OFFSET)).thenReturn(true);

        // Execute
        brick.onCollisionFromBelow(player);

        // Verify
        assertThat(playerData.getCoins()).as("Coins").isEqualTo(1);
        verify(brickBlockMotionManager, times(1)).spawnBounce(any(), any(), any(), any());
    }

    @Test
    @DisplayName("A tail and a kicked shell give a coin and keep the brick, as a head hit does")
    void aTailAndAShellActLikeAHeadHit() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 3));
        final LevelScenePlayer player = player();

        // Execute
        brick.onTailAttack(player);
        tick(20);
        brick.onKickedObjectStrike(player);
        tick(20);
        brick.onKickedObjectStrike(player);

        // Verify
        assertThat(playerData.getCoins()).as("Coins").isEqualTo(3);
        verify(brickBlockMotionManager, times(2)).spawnBounce(eq(gameEngine), eq(OFFSET), any(), any());
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-3", "many"})
    @DisplayName("A numberOfCoins below 1 or not a number means a single coin")
    void anUnusableNumberMeansOne(final String numberOfCoins) {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", numberOfCoins));

        // Execute
        brick.onCollisionFromBelow(player());

        // Verify
        assertThat(brick.getNumberOfCoins()).isEqualTo(1);
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
    }

    @Test
    @DisplayName("numberOfCoins is read from the text the editor stores")
    void theNumberIsReadFromText() {
        // Prepare & Execute
        final Block brick = coinBrick(Map.of("numberOfCoins", "10"));

        // Verify
        assertThat(brick.getNumberOfCoins()).isEqualTo(10);
    }

    @Test
    @DisplayName("numberOfCoins is disregarded on a question block and on a brick with another reward")
    void theNumberIsDisregardedElsewhere() {
        // Prepare
        final Block questionBlock = block("QUESTION_BLOCK", Map.of("reward", "COIN", "numberOfCoins", 10));
        final Block leafBrick = block("BRICK_BLOCK_WITH_REWARD", Map.of("reward", "SUPER_LEAF", "numberOfCoins", 10));

        // Execute
        questionBlock.onCollisionFromBelow(player());

        // Verify
        assertThat(questionBlock.getNumberOfCoins()).as("Question block").isEqualTo(1);
        assertThat(leafBrick.getNumberOfCoins()).as("Leaf brick").isEqualTo(1);
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, ColorVariant.DEFAULT);
    }

    @Test
    @DisplayName("A hidden coin brick with coins left after its first hit shows itself as a solid brick")
    void aHiddenCoinBrickShowsItself() {
        // Prepare
        final Block brick = coinBrick(Map.of("numberOfCoins", 10, "invisible", true));

        // Execute
        brick.onCollisionFromBelow(player());

        // Verify
        assertThat(brick.isHidden()).as("Hidden").isFalse();
        assertThat(brick.isCollidable()).as("Solid").isTrue();
        verify(brickBlockAnimator).add(brick);
        verify(levelObjectService, never()).createEmptyBlock(any(), any(), any());
    }

    @Test
    @DisplayName("A coin brick in color variant 3 bounces, pops its coins and leaves its empty block in variant 3")
    void theBlocksEffectsTakeItsVariant() {
        // Prepare
        final ColorVariant three = new ColorVariant(3);
        final Block brick = coinBrick(Map.of("numberOfCoins", 2, ColorVariant.ATTRIBUTE, 3));
        final LevelScenePlayer player = player();

        // Execute
        brick.onCollisionFromBelow(player);
        tick(10);
        brick.onCollisionFromBelow(player);

        // Verify
        assertThat(brick.getColorVariant()).isEqualTo(three);
        verify(brickBlockMotionManager).spawnBounce(eq(gameEngine), eq(OFFSET), eq(three), any());
        verify(coinRewardMotionManager, times(2))
            .spawnCoinReward(eq(gameEngine), any(), eq(OFFSET), eq(three), anyInt());
        verify(levelObjectService).createEmptyBlock(gameEngine, OFFSET, three);
    }

    @Test
    @DisplayName("A Super Leaf from a block in color variant 3 is drawn in variant 3")
    void aDispensedLeafTakesTheBlocksVariant() {
        // Prepare
        final Block block = block("QUESTION_BLOCK", Map.of("reward", "SUPER_LEAF", ColorVariant.ATTRIBUTE, 3));
        final LevelScenePlayer player = player();

        // Execute
        block.onCollisionFromBelow(player);

        // Verify
        verify(superLeaf).wear(new ColorVariant(3));
    }

    private void tick(final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            multiCoinRun.update();
        }
    }

    private Block coinBrick(final Map<String, Object> data) {
        return coinBrick(OFFSET, data);
    }

    private Block coinBrick(final Coordinates offset, final Map<String, Object> data) {
        final Map<String, Object> withReward = new HashMap<>(data);
        withReward.put("reward", "COIN");
        return block(offset, "BRICK_BLOCK_WITH_REWARD", withReward);
    }

    private Block block(final String blockType, final Map<String, Object> data) {
        return block(OFFSET, blockType, data);
    }

    private Block block(final Coordinates offset, final String blockType, final Map<String, Object> data) {
        final Map<String, Object> withType = new HashMap<>(data);
        withType.put("blockType", blockType);
        final Block block = new Block(gameEngine, mock(ImageResource.class), offset);
        block.configure(new LevelObjectData(withType));
        return block;
    }

    private LevelScenePlayer player() {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPlayerData()).thenReturn(playerData);
        when(player.getGameEngine()).thenReturn(gameEngine);
        when(player.getCollisionGrid()).thenReturn(collisionGrid);
        when(player.isLarge()).thenReturn(true);
        return player;
    }

    private Geometry bakedLayerGeometry() {
        final int width = COLUMNS * TILE_SPRITE_SIZE;
        final int height = ROWS * TILE_SPRITE_SIZE;
        final Image image = new Image(RGBA8, width, height, createByteBuffer(width * height * 4), sRGB);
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
}
