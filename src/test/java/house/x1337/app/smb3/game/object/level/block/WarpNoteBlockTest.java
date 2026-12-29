package house.x1337.app.smb3.game.object.level.block;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.shader.VarType;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.block.animator.WarpNoteBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.motion.CoinRewardMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.NoteBlockBounceMotionManager;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.service.LevelObjectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.util.Map;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.texture.image.ColorSpace.sRGB;
import static com.jme3.util.BufferUtils.createByteBuffer;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The warp note block is hidden when the level starts, shows itself as a note block when the player's head or tail
 * strikes it, and is a note block from then on, which never holds a reward. See {@code kb/note-block.md}, "Warp note
 * block".
 */
class WarpNoteBlockTest {
    private static final int COLUMNS = 8;
    private static final int ROWS = 8;
    private static final Coordinates OFFSET = of(3, 4);

    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final WarpNoteBlockAnimator warpNoteBlockAnimator = mock(WarpNoteBlockAnimator.class);
    private final NoteBlockBounceMotionManager bounceManager = mock(NoteBlockBounceMotionManager.class);
    private final CoinRewardMotionManager coinRewardMotionManager = mock(CoinRewardMotionManager.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private final int[] framePixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
    private final Geometry bakedLayerGeometry = bakedLayerGeometry();
    private final LevelSceneDimensions dimensions = new LevelSceneDimensions(COLUMNS, ROWS);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private GameEngine gameEngine;

    @BeforeEach
    void prepare() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(dimensions);
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS)).thenReturn(bakedLayerGeometry);
        when(warpNoteBlockAnimator.getCurrentFramePixels(any())).thenReturn(framePixels);
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == SoundPlayer.class) {
                return soundPlayer;
            }
            if (type == WarpNoteBlockAnimator.class) {
                return warpNoteBlockAnimator;
            }
            if (type == NoteBlockBounceMotionManager.class) {
                return bounceManager;
            }
            if (type == CoinRewardMotionManager.class) {
                return coinRewardMotionManager;
            }
            if (type == LevelObjectService.class) {
                return levelObjectService;
            }
            if (type == PowerSwitchTimeWindow.class) {
                return new PowerSwitchTimeWindow();
            }
            return mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("It is a hidden note block when the level starts, air for everything, without any flag")
    void itStartsHidden() {
        // Prepare
        final Block block = warpNoteBlock();

        // Execute & Verify
        assertThat(block.isHidden()).as("Hidden").isTrue();
        assertThat(block.isCollidable()).as("Solid").isFalse();
        assertThat(block.getType()).isEqualTo(NOTE_BLOCK_WARP);
        assertThat(block.getAnimator()).isSameAs(warpNoteBlockAnimator);
    }

    @Test
    @DisplayName("A head hit reveals it: registered with the animator and baked into its cell before it bounces up")
    void aHeadHitRevealsIt() {
        // Prepare
        final Block block = warpNoteBlock();
        final LevelScenePlayer player = player();

        // Execute
        block.onCollisionFromBelow(player);

        // Verify
        final InOrder inOrder = inOrder(warpNoteBlockAnimator, bounceManager, player);
        inOrder.verify(warpNoteBlockAnimator).add(block);
        inOrder.verify(warpNoteBlockAnimator).writeTile(eq(dimensions), any(), eq(framePixels), eq(OFFSET), anyInt());
        inOrder.verify(bounceManager).spawnBounceUp(
            gameEngine,
            OFFSET,
            ColorVariant.DEFAULT,
            warpNoteBlockAnimator,
            true
        );
        inOrder.verify(player).bounceOffBumpedBlock();
        assertThat(block.isHidden()).as("Hidden afterwards").isFalse();
        assertThat(block.isCollidable()).as("Solid afterwards").isTrue();
        assertNoReward();
    }

    @Test
    @DisplayName("A tail reveals it the same way, with the bump sound and the push")
    void aTailRevealsIt() {
        // Prepare
        final Block block = warpNoteBlock();
        final LevelScenePlayer player = player();

        // Execute
        block.onTailAttack(player);

        // Verify
        final InOrder inOrder = inOrder(warpNoteBlockAnimator, bounceManager);
        inOrder.verify(warpNoteBlockAnimator).add(block);
        inOrder.verify(warpNoteBlockAnimator).writeTile(eq(dimensions), any(), eq(framePixels), eq(OFFSET), anyInt());
        inOrder.verify(bounceManager).spawnBounceUp(
            gameEngine,
            OFFSET,
            ColorVariant.DEFAULT,
            warpNoteBlockAnimator,
            true
        );
        verify(soundPlayer).play(BLOCK);
        verify(player).bounceOffBumpedBlock();
        assertThat(block.isHidden()).isFalse();
        assertNoReward();
    }

    @Test
    @DisplayName("A kicked shell passes through it without revealing it")
    void aKickedShellDoesNotRevealIt() {
        // Prepare
        final Block block = warpNoteBlock();

        // Execute
        block.onKickedObjectStrike(player());

        // Verify
        assertThat(block.isHidden()).isTrue();
        verifyNoInteractions(warpNoteBlockAnimator, bounceManager, soundPlayer);
    }

    @Test
    @DisplayName("Landing on it or walking through it reveals nothing while it is hidden")
    void landingOrWalkingDoesNotRevealIt() {
        // Prepare
        final Block block = warpNoteBlock();
        final LevelScenePlayer player = player();

        // Execute
        block.onCollisionFromAbove(player);
        final boolean bumped = block.onCollisionFromTheSide(player);
        block.onPlayerOverlap(player);

        // Verify
        assertThat(bumped).isFalse();
        assertThat(block.isHidden()).isTrue();
        verify(bounceManager, never()).spawnBounceDown(any(), any(), any(), any(), any(), anyBoolean());
        verifyNoInteractions(warpNoteBlockAnimator, soundPlayer);
    }

    @Test
    @DisplayName("Revealed, landing on it starts a ride that knows the block warps, and it is revealed only once")
    void onceRevealedItIsANoteBlockThatWarps() {
        // Prepare
        final Block block = warpNoteBlock();
        final LevelScenePlayer player = player();
        block.onCollisionFromBelow(player);

        // Execute
        block.onCollisionFromBelow(player);
        block.onCollisionFromAbove(player);

        // Verify
        verify(warpNoteBlockAnimator).add(block);
        verify(bounceManager).spawnBounceDown(
            gameEngine,
            OFFSET,
            ColorVariant.DEFAULT,
            warpNoteBlockAnimator,
            player,
            true
        );
        verify(soundPlayer, times(3)).play(BLOCK);
        assertNoReward();
    }

    private void assertNoReward() {
        verifyNoInteractions(levelObjectService, coinRewardMotionManager, collisionGrid);
    }

    private Block warpNoteBlock() {
        final Block block = new Block(gameEngine, mock(ImageResource.class), OFFSET);
        block.configure(new LevelObjectData(Map.of("blockType", "NOTE_BLOCK_WARP")));
        return block;
    }

    private LevelScenePlayer player() {
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(new PlayerPosition());
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getPlayerData()).thenReturn(new PlayerData());
        when(player.getGameEngine()).thenReturn(gameEngine);
        when(player.getCollisionGrid()).thenReturn(collisionGrid);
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
