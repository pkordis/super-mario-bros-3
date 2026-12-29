package house.x1337.app.smb3.game.object.level.block;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.block.animator.WoodBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.motion.CoinRewardMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.NoteBlockBounceMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.WoodBlockBounceMotionManager;
import house.x1337.app.smb3.game.object.level.reward.SuperLeaf;
import house.x1337.app.smb3.game.object.level.reward.SuperMushroom;
import house.x1337.app.smb3.game.object.level.reward.motion.SuperLeafMotionManager;
import house.x1337.app.smb3.game.object.level.reward.motion.SuperMushroomMotionManager;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.service.LevelObjectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.LEFT;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.RIGHT;
import static house.x1337.app.smb3.enumeration.BlockType.WOOD_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.BlockType.WOOD_BLOCK_WITH_REWARD;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * A wood block bumps when the player runs into its side, or when a tail or a kicked shell strikes it, and gives up its
 * reward, if it holds one, on the first bump only. Its top and bottom are plain solid.
 */
class WoodBlockTest {
    private static final Coordinates OFFSET = of(3, 4);
    private static final int BLOCK_LEFT = OFFSET.x() * TILE_SPRITE_SIZE;

    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final WoodBlockAnimator woodBlockAnimator = mock(WoodBlockAnimator.class);
    private final WoodBlockBounceMotionManager woodBounceManager = mock(WoodBlockBounceMotionManager.class);
    private final NoteBlockBounceMotionManager noteBounceManager = mock(NoteBlockBounceMotionManager.class);
    private final SuperLeafMotionManager leafManager = mock(SuperLeafMotionManager.class);
    private final SuperMushroomMotionManager mushroomManager = mock(SuperMushroomMotionManager.class);
    private final CoinRewardMotionManager coinRewardMotionManager = mock(CoinRewardMotionManager.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final SuperLeaf leaf = mock(SuperLeaf.class);
    private final SuperMushroom mushroom = mock(SuperMushroom.class);
    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        final Map<Class<?>, Object> beans = Map.ofEntries(
            Map.entry(SoundPlayer.class, soundPlayer),
            Map.entry(WoodBlockAnimator.class, woodBlockAnimator),
            Map.entry(WoodBlockBounceMotionManager.class, woodBounceManager),
            Map.entry(NoteBlockBounceMotionManager.class, noteBounceManager),
            Map.entry(SuperLeafMotionManager.class, leafManager),
            Map.entry(SuperMushroomMotionManager.class, mushroomManager),
            Map.entry(CoinRewardMotionManager.class, coinRewardMotionManager),
            Map.entry(LevelObjectService.class, levelObjectService),
            Map.entry(PowerSwitchTimeWindow.class, new PowerSwitchTimeWindow()),
            Map.entry(SuperLeaf.class, leaf),
            Map.entry(SuperMushroom.class, mushroom)
        );
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            return beans.containsKey(type) ? beans.get(type) : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Run into from the left, it bumps right, with the bump sound")
    void runIntoFromTheLeftItBumpsRight() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of());
        final LevelScenePlayer player = playerAt(BLOCK_LEFT - 14, false);

        // Execute
        final boolean reacted = woodBlock.onCollisionFromTheSide(player);

        // Verify
        assertThat(reacted).isTrue();
        verify(woodBounceManager).spawnSideBump(
            gameEngine,
            OFFSET,
            ColorVariant.DEFAULT,
            woodBlockAnimator,
            player,
            RIGHT
        );
        verify(soundPlayer).play(BLOCK);
    }

    @Test
    @DisplayName("Run into from the right, it bumps left")
    void runIntoFromTheRightItBumpsLeft() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of());
        final LevelScenePlayer player = playerAt(BLOCK_LEFT + 14, false);

        // Execute
        woodBlock.onCollisionFromTheSide(player);

        // Verify
        verify(woodBounceManager).spawnSideBump(
            gameEngine,
            OFFSET,
            ColorVariant.DEFAULT,
            woodBlockAnimator,
            player,
            LEFT
        );
    }

    @Test
    @DisplayName("While it bumps, running into it again does nothing")
    void aBumpingBlockDoesNotReact() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of());
        final LevelScenePlayer player = playerAt(BLOCK_LEFT - 14, false);
        when(woodBounceManager.isBounceActiveAt(OFFSET)).thenReturn(true);

        // Execute
        final boolean reacted = woodBlock.onCollisionFromTheSide(player);

        // Verify
        assertThat(reacted).isFalse();
        verify(woodBounceManager, never()).spawnSideBump(any(), any(), any(), any(), any(), any());
        verifyNoInteractions(soundPlayer);
    }

    @Test
    @DisplayName("Its top and bottom are plain solid: no bump, no push and no reward")
    void itsTopAndBottomArePlainSolid() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of("reward", "SUPER_LEAF"));
        final LevelScenePlayer player = playerAt(BLOCK_LEFT, true);

        // Execute
        woodBlock.onCollisionFromBelow(player);
        woodBlock.onCollisionFromAbove(player);

        // Verify
        verifyNoInteractions(woodBounceManager, noteBounceManager, leafManager, mushroomManager, levelObjectService);
        verify(player, never()).bounceOffBumpedBlock();
        assertThat(woodBlock.getReward()).isEqualTo(SUPER_LEAF);
        assertThat(woodBlock.isCollidable()).isTrue();
        assertThat(woodBlock.isPassableForPlayers()).isFalse();
    }

    @Test
    @DisplayName("A tail bumps it up and pushes the player down; a kicked shell bumps it up and pushes nobody")
    void aTailAndAShellBumpItUp() {
        // Prepare
        final Block tailed = woodBlock(Map.of());
        final LevelScenePlayer tailPlayer = playerAt(BLOCK_LEFT - 20, false);
        final LevelScenePlayer shellPlayer = playerAt(BLOCK_LEFT - 20, false);

        // Execute
        tailed.onTailAttack(tailPlayer);
        woodBlock(Map.of()).onKickedObjectStrike(shellPlayer);

        // Verify
        verify(woodBounceManager, times(2)).spawnBumpUp(gameEngine, OFFSET, ColorVariant.DEFAULT, woodBlockAnimator);
        verify(tailPlayer).bounceOffBumpedBlock();
        verify(shellPlayer, never()).bounceOffBumpedBlock();
        verify(soundPlayer, times(2)).play(BLOCK);
    }

    @Test
    @DisplayName("A tail on a block still bumping does nothing, and pushes nobody")
    void aTailOnABumpingBlockDoesNothing() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of());
        final LevelScenePlayer player = playerAt(BLOCK_LEFT - 20, false);
        when(woodBounceManager.isBounceActiveAt(OFFSET)).thenReturn(true);

        // Execute
        woodBlock.onTailAttack(player);

        // Verify
        verify(woodBounceManager, never()).spawnBumpUp(any(), any(), any(), any());
        verify(player, never()).bounceOffBumpedBlock();
    }

    @Test
    @DisplayName("The reward comes out of the top on the first bump, from the side or by the tail, and never again")
    void theRewardComesOutOnce() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of("reward", "SUPER_LEAF"));
        final LevelScenePlayer player = playerAt(BLOCK_LEFT - 14, false);

        // Execute
        woodBlock.onCollisionFromTheSide(player);
        woodBlock.onCollisionFromTheSide(player);
        woodBlock.onTailAttack(player);

        // Verify
        verify(leafManager, times(1)).spawn(leaf);
        verify(leaf, never()).dropOutOfTheBlockBelow();
        verify(woodBounceManager, times(2)).spawnSideBump(any(), any(), any(), any(), any(), any());
        verify(woodBounceManager).spawnBumpUp(gameEngine, OFFSET, ColorVariant.DEFAULT, woodBlockAnimator);
    }

    @Test
    @DisplayName("A kicked shell gives the reward up too")
    void aShellGivesTheRewardUp() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of("reward", "SUPER_LEAF"));

        // Execute
        woodBlock.onKickedObjectStrike(playerAt(BLOCK_LEFT - 20, false));

        // Verify
        verify(leafManager).spawn(leaf);
    }

    @Test
    @DisplayName("Once its reward is out it is a wood block without one, in place, keeping its look and its bump")
    void itIsAPlainWoodBlockAfterwards() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of("reward", "SUPER_LEAF"));

        // Execute
        woodBlock.onCollisionFromTheSide(playerAt(BLOCK_LEFT - 14, false));

        // Verify
        assertThat(woodBlock.getBlockType()).isEqualTo(WOOD_BLOCK_NO_REWARD);
        assertThat(woodBlock.getType()).isEqualTo(LevelObjectTypeSingleTiled.WOOD_BLOCK_NO_REWARD);
        assertThat(woodBlock.getReward()).isNull();
        assertThat(woodBlock.getAnimator()).isSameAs(woodBlockAnimator);
        verifyNoInteractions(levelObjectService, collisionGrid);
    }

    @Test
    @DisplayName("A small player is given a mushroom in place of the leaf, as by any reward block")
    void aSmallPlayerGetsAMushroom() {
        // Prepare
        final Block woodBlock = woodBlock(Map.of("reward", "SUPER_LEAF"));

        // Execute
        woodBlock.onCollisionFromTheSide(playerAt(BLOCK_LEFT - 13, true));

        // Verify
        verify(mushroomManager).spawn(mushroom);
        verify(mushroom, never()).dropOutOfTheBlockBelow();
        verifyNoInteractions(leafManager);
    }

    @Test
    @DisplayName("Without a reward it only bumps: a reward block without one and a plain wood block alike")
    void withoutARewardItOnlyBumps() {
        // Prepare
        final Block unconfigured = woodBlock(Map.of());
        final Block plain = new Block(gameEngine, mock(ImageResource.class), OFFSET);
        plain.configure(new LevelObjectData(Map.of("blockType", "WOOD_BLOCK_NO_REWARD", "reward", "SUPER_LEAF")));
        final LevelScenePlayer player = playerAt(BLOCK_LEFT - 14, false);

        // Execute
        unconfigured.onCollisionFromTheSide(player);
        plain.onTailAttack(player);

        // Verify
        assertThat(unconfigured.getReward()).as("No coin by default").isNull();
        assertThat(plain.getReward()).isNull();
        assertThat(plain.getBlockType()).isEqualTo(WOOD_BLOCK_NO_REWARD);
        verifyNoInteractions(leafManager, mushroomManager, coinRewardMotionManager);
        verify(woodBounceManager).spawnSideBump(any(), any(), any(), any(), any(), any());
        verify(woodBounceManager).spawnBumpUp(gameEngine, OFFSET, ColorVariant.DEFAULT, woodBlockAnimator);
    }

    @Test
    @DisplayName("Another block does not react to the player running into its side")
    void otherBlocksIgnoreSideContact() {
        // Prepare
        final Block noteBlock = new Block(gameEngine, mock(ImageResource.class), OFFSET);
        noteBlock.configure(new LevelObjectData(Map.of("blockType", "NOTE_BLOCK_NO_REWARD")));

        // Execute
        final boolean reacted = noteBlock.onCollisionFromTheSide(playerAt(BLOCK_LEFT - 14, false));

        // Verify
        assertThat(reacted).isFalse();
        verifyNoInteractions(woodBounceManager, noteBounceManager);
    }

    private Block woodBlock(final Map<String, String> extra) {
        final Block block = new Block(gameEngine, mock(ImageResource.class), OFFSET);
        final Map<String, Object> data = new HashMap<>(extra);
        data.put("blockType", WOOD_BLOCK_WITH_REWARD.name());
        block.configure(new LevelObjectData(data));
        return block;
    }

    private LevelScenePlayer playerAt(final double x, final boolean small) {
        position.setX(x);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getPlayerData()).thenReturn(new PlayerData());
        when(player.getGameEngine()).thenReturn(gameEngine);
        when(player.getCollisionGrid()).thenReturn(collisionGrid);
        when(player.isSmall()).thenReturn(small);
        return player;
    }
}
