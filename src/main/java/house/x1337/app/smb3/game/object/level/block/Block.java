package house.x1337.app.smb3.game.object.level.block;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.enumeration.BlockType;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.RewardDispenseSide;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.RewardDispensingLevelObject;
import house.x1337.app.smb3.game.object.level.block.animator.BrickBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.animator.NoteBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.animator.QuestionBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.animator.SwitchBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.animator.WarpNoteBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.animator.WoodBlockAnimator;
import house.x1337.app.smb3.game.object.level.block.motion.BrickBlockMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.CoinRewardMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.NoteBlockBounceMotionManager;
import house.x1337.app.smb3.game.object.level.block.motion.WoodBlockBounceMotionManager;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.service.LevelObjectService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.BlockType.BRICK_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.BlockType.BRICK_BLOCK_WITH_REWARD;
import static house.x1337.app.smb3.enumeration.BlockType.BRICK_SWITCH_BLOCK_SPAWNER;
import static house.x1337.app.smb3.enumeration.BlockType.NOTE_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.BlockType.NOTE_BLOCK_WARP;
import static house.x1337.app.smb3.enumeration.BlockType.NOTE_BLOCK_WITH_REWARD;
import static house.x1337.app.smb3.enumeration.BlockType.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.BlockType.QUESTION_SWITCH_BLOCK_SPAWNER;
import static house.x1337.app.smb3.enumeration.BlockType.WOOD_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.BlockType.WOOD_BLOCK_WITH_REWARD;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.RewardDispenseSide.ABOVE;
import static house.x1337.app.smb3.enumeration.RewardDispenseSide.BELOW;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.COIN;
import static house.x1337.app.smb3.model.game.Coordinates.of;

/**
 * A single-tile block, one class for every {@link BlockType}: question blocks, bricks (breakable or with a
 * reward), switch spawners, note blocks (plain, with a reward, warp) and wood blocks. The type picks the look
 * ({@link #getAnimator()}) and whether a hit dispenses a reward or breaks the block. See
 * kb/code-notes/Block.md for each type, and kb/note-block.md, kb/wood-block.md, kb/invisible-block.md.
 */
@Slf4j
@Getter
@Prototype
@RequiredArgsConstructor
public class Block implements AnimatableLevelObject, BreakableBrickCapabilities, RewardDispensingLevelObject {
    private static final String NUMBER_OF_COINS = "numberOfCoins";

    private final QuestionBlockAnimator questionBlockAnimator = getBean(QuestionBlockAnimator.class);
    private final BrickBlockAnimator brickBlockAnimator = getBean(BrickBlockAnimator.class);
    private final NoteBlockAnimator noteBlockAnimator = getBean(NoteBlockAnimator.class);
    private final WarpNoteBlockAnimator warpNoteBlockAnimator = getBean(WarpNoteBlockAnimator.class);
    private final WoodBlockAnimator woodBlockAnimator = getBean(WoodBlockAnimator.class);
    private final CoinRewardMotionManager coinRewardMotionManager = getBean(CoinRewardMotionManager.class);
    private final NoteBlockBounceMotionManager noteBlockBounceMotionManager = getBean(
        NoteBlockBounceMotionManager.class
    );
    private final WoodBlockBounceMotionManager woodBlockBounceMotionManager = getBean(
        WoodBlockBounceMotionManager.class
    );
    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final LevelObjectService levelObjectService = getBean(LevelObjectService.class);
    private final BrickBlockMotionManager brickBlockMotionManager = getBean(BrickBlockMotionManager.class);
    private final MultiCoinRun multiCoinRun = getBean(MultiCoinRun.class);

    private final GameEngine gameEngine;
    private final ImageResource imageResource;
    private final Coordinates offset;

    private LevelObjectType type;
    private ItemType reward;
    private BlockType blockType;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;
    private boolean invisible;
    private int numberOfCoins = 1;
    private int coinsGiven;

    @Override
    public void configure(final LevelObjectData data) {
        blockType = data
            .getEnum(BlockType.class, "blockType")
            .orElseThrow();
        type = Enum.valueOf(LevelObjectTypeSingleTiled.class, blockType.name());
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        if (blockType == NOTE_BLOCK_WARP) {
            invisible = true;
            return;
        }
        if (data.getBoolean("invisible")) {
            invisible = hasReward() && !isNoteBlock();
            if (!invisible) {
                log.warn("Block {} at {}x{} cannot be invisible, flag disregarded", blockType, offset.x(), offset.y());
            }
        }
        if (blockType == WOOD_BLOCK_WITH_REWARD) {
            // Without one the wood block only bumps
            reward = data
                .getEnum(ItemType.class, "reward")
                .orElse(null);
            return;
        }
        if (!hasReward()) {
            warnIfNumberOfCoinsIsSet(data);
            return;
        }
        reward = data
            .getEnum(ItemType.class, "reward")
            .orElse(ItemType.COIN);
        configureNumberOfCoins(data);
        log.debug(
            "Reward block {} at {}x{}, configured with reward {}",
            blockType,
            offset.x(),
            offset.y(),
            reward
        );
    }

    /** A coin brick gives up to {@code numberOfCoins} coins, 1 when the value is missing or unusable. */
    private void configureNumberOfCoins(final LevelObjectData data) {
        if (blockType != BRICK_BLOCK_WITH_REWARD || reward != ItemType.COIN) {
            warnIfNumberOfCoinsIsSet(data);
            return;
        }
        numberOfCoins = data.getInteger(NUMBER_OF_COINS).orElse(1);
        if (numberOfCoins < 1) {
            log.warn("Coin brick at {}x{} has numberOfCoins {}, using 1", offset.x(), offset.y(), numberOfCoins);
            numberOfCoins = 1;
        }
    }

    private void warnIfNumberOfCoinsIsSet(final LevelObjectData data) {
        if (data.asMap() != null && data.asMap().containsKey(NUMBER_OF_COINS)) {
            log.warn(
                "Block {} at {}x{} is not a coin brick, numberOfCoins disregarded",
                blockType,
                offset.x(),
                offset.y()
            );
        }
    }

    @Override
    public void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        if (isWoodBlock()) {
            // A plain ceiling, silent as every other
            return;
        }
        if (isNoteBlock()) {
            revealIfHidden();
            bounceNoteBlockUp();
            dispenseTheRewardOnce(levelScenePlayer, ABOVE);
            getSoundPlayer().play(BLOCK);
            levelScenePlayer.bounceOffBumpedBlock();
        } else if (hasReward()) {
            hit(levelScenePlayer);
            getSoundPlayer().play(BLOCK);
            levelScenePlayer.bounceOffBumpedBlock();
        } else {
            hitBrickFromBelow(levelScenePlayer);
        }
    }

    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (strikeFromTheSide(levelScenePlayer)) {
            levelScenePlayer.bounceOffBumpedBlock();
        }
    }

    @Override
    public void onKickedObjectStrike(final LevelScenePlayer levelScenePlayer) {
        if (invisible) {
            return;
        }
        strikeFromTheSide(levelScenePlayer);
    }

    /**
     * A wood block the player runs into bumps away from them and pushes them back. Once it bumps, it does not react
     * again until the bump is over.
     */
    @Override
    public boolean onCollisionFromTheSide(final LevelScenePlayer levelScenePlayer) {
        if (!isWoodBlock() || woodBlockBounceMotionManager.isBounceActiveAt(offset)) {
            return false;
        }
        final boolean playerOnTheLeft = levelScenePlayer.getPosition().getX() < offset.x() * TILE_SPRITE_SIZE;
        woodBlockBounceMotionManager.spawnSideBump(
            gameEngine,
            offset,
            colorVariant,
            getAnimator(),
            levelScenePlayer,
            playerOnTheLeft ? BlockBounceDirection.RIGHT : BlockBounceDirection.LEFT
        );
        dispenseTheRewardOnce(levelScenePlayer, ABOVE);
        getSoundPlayer().play(BLOCK);
        return true;
    }

    /**
     * A player landing on a note block sinks with it and is launched back up. Landing again while the block still
     * bounces, or landing on a second note block during the ride, does nothing.
     */
    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (!isNoteBlock()
            || invisible
            || levelScenePlayer.getRuntimeState().isRidingNoteBlock()
            || noteBlockBounceMotionManager.isBounceActiveAt(offset)) {
            return;
        }
        noteBlockBounceMotionManager.spawnBounceDown(
            gameEngine,
            offset,
            colorVariant,
            getAnimator(),
            levelScenePlayer,
            blockType == NOTE_BLOCK_WARP
        );
        dispenseTheRewardOnce(levelScenePlayer, BELOW);
        getSoundPlayer().play(BLOCK);
    }

    /** A sinking note block lets the player riding it sink with it. */
    @Override
    public boolean isPassableForPlayers() {
        return isNoteBlock() && noteBlockBounceMotionManager.isSinkingAt(offset);
    }

    /** During a P-Switch a breakable brick reads as a coin, and touching it collects it for good, with no score. */
    @Override
    public void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        if (!isCoinSubstituted()) {
            return;
        }
        final LevelSceneDimensions dimensions = gameEngine.getLevelScene().getDimensions();
        final Geometry interactiveObjectsLayerGeometry = gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS);

        // Retire the tile from the animator before erasing it, or the next frame flip repaints the coin
        // over the hole.
        getAnimator().unregisterAt(offset);
        eraseFromBakedTexture(interactiveObjectsLayerGeometry, dimensions);
        levelScenePlayer
            .getCollisionGrid()
            .removeLevelObjectAt(offset);
        collectCoin(levelScenePlayer);

        log.debug("Brick collected as coin at {}x{}", offset.x(), offset.y());
    }

    /** A hidden block, and a breakable brick during a P-Switch (a coin then), are not solid. */
    @Override
    public boolean isCollidable() {
        return !invisible && !isCoinSubstituted();
    }

    @Override
    public boolean isHidden() {
        return invisible;
    }

    private void hit(final LevelScenePlayer levelScenePlayer) {
        if (coinsGiven > 0 && brickBlockMotionManager.isBlockBumpActiveAt(offset)) {
            // A coin brick still bouncing from its last coin gives nothing
            return;
        }
        if (keepsCoinsAfterThisOne()) {
            giveACoinAndStay(levelScenePlayer);
            return;
        }
        multiCoinRun.end(this);
        invisible = false;
        final StaticEnvironmentCollisionGrid collisionGrid = levelScenePlayer.getCollisionGrid();
        final GameEngine gameEngine = levelScenePlayer.getGameEngine();
        final LevelSceneDimensions dimensions = gameEngine.getLevelScene().getDimensions();
        final Geometry interactiveObjectsLayerGeometry = gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS);

        // Step 1: Stop shimmer animation and erase this block's tile from the baked texture.
        getAnimator().unregisterAt(offset);
        eraseFromBakedTexture(interactiveObjectsLayerGeometry, dimensions);

        // Step 2: Place a fresh EmptyBlock at the same position in the collision grid.
        final EmptyBlock emptyBlock = levelObjectService.createEmptyBlock(gameEngine, offset, colorVariant);
        collisionGrid.placeLevelObjectAt(offset, emptyBlock);

        // Step 3: Bake the empty block tile directly into the texture.
        bakeTileToTexture(
            interactiveObjectsLayerGeometry,
            dimensions,
            offset,
            emptyBlock
                .getImageResource()
                .getRgbData()
        );

        // Step 4: Immediately fire the one-shot bounce on the replacement block.
        emptyBlock.triggerBounce(gameEngine);

        // Step 5: Dispense the reward based on configured type.
        dispenseReward(levelScenePlayer, ABOVE);
    }

    /**
     * Whether the coin of this hit leaves the coin brick in place: coins are left after it, and the brick's run is on.
     * The first hit starts the run.
     */
    private boolean keepsCoinsAfterThisOne() {
        if (numberOfCoins - coinsGiven <= 1) {
            return false;
        }
        if (coinsGiven == 0) {
            multiCoinRun.start(this);
            return true;
        }
        return multiCoinRun.isRunningFor(this);
    }

    private void giveACoinAndStay(final LevelScenePlayer levelScenePlayer) {
        revealIfHidden();
        bumpBrick();
        coinsGiven++;
        dispenseReward(levelScenePlayer, ABOVE);
    }

    /**
     * Breakable-brick hit by large Mario: remove from the collision grid, stop the shimmer, erase the
     * tile, spawn the four flying fragments, and award 10 points. Shared with the P-Switch-substituted
     * coin via {@link BreakableBrickCapabilities}.
     */
    @Override
    public void onCoinDispensed(final LevelScenePlayer levelScenePlayer) {
        coinRewardMotionManager
            .spawnCoinReward(
                levelScenePlayer.getGameEngine(),
                SCORE_100,
                offset,
                colorVariant,
                levelScenePlayer.getCollisionGrid().getBumpProbeY()
            )
            .whenCompleteAsync((score, error) -> {
                // The score is awarded after the coin flipping is complete and before the score's integer is rendered
                // popping in the air
                levelScenePlayer.getPlayerData().addPoints(score);
            });
        // Here rather than in the callback above, which runs off the engine's thread
        collectCoin(levelScenePlayer);
    }

    /** Counts a coin, with its sound, and the extra-life sound when it is the hundredth. */
    private void collectCoin(final LevelScenePlayer levelScenePlayer) {
        getSoundPlayer().play(COIN);
        if (levelScenePlayer.getPlayerData().addCoin()) {
            getSoundPlayer().play(SoundEffect.ONE_UP);
        }
    }

    /**
     * Places the P-Switch, in a puff of smoke, in the cell directly above this spawner, replacing what is there.
     * See kb/code-notes/Block.md, "onSwitchBlockDispensed".
     */
    @Override
    public void onSwitchBlockDispensed(final LevelScenePlayer levelScenePlayer) {
        if (offset.y() <= 0) {
            log.warn(
                "Switch block spawner at {}x{} sits on the top row; there is no cell above to spawn into",
                offset.x(),
                offset.y()
            );
            return;
        }
        final Coordinates switchOffset = of(offset.x(), offset.y() - 1);
        final SwitchBlock switchBlock = getBean(SwitchBlock.class, gameEngine, switchOffset);
        switchBlock.setColorVariant(colorVariant);
        final SwitchBlockAnimator switchBlockAnimator = switchBlock.getSwitchBlockAnimator();

        levelScenePlayer
            .getCollisionGrid()
            .placeLevelObjectAt(switchOffset, switchBlock);
        switchBlockAnimator.add(switchBlock);

        // Paint frame 0 straight away: the animator only repaints on its own frame flip, so without
        // this the switch would stay invisible for up to a full frame interval after appearing.
        bakeTileToTexture(
            gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS),
            gameEngine.getLevelScene().getDimensions(),
            switchOffset,
            switchBlockAnimator
                .framesOf(switchBlock)
                .getFrameRgbData(0)
        );

        // The puff of smoke is spawned at the very same cell, so it starts on the tick the switch appears.
        getBean(PoofMotionManager.class).spawn(gameEngine, switchOffset);

        log.debug("Switch block spawned at {}x{}", switchOffset.x(), switchOffset.y());
    }

    private boolean hasReward() {
        return blockType.isAnyOf(
            QUESTION_BLOCK,
            BRICK_BLOCK_WITH_REWARD,
            BRICK_SWITCH_BLOCK_SPAWNER,
            NOTE_BLOCK_WITH_REWARD,
            QUESTION_SWITCH_BLOCK_SPAWNER
        );
    }

    /**
     * A tail or a kicked object strikes the block from the side: a note, wood or reward block bounces, a breakable
     * brick breaks.
     *
     * @return whether the block bounced
     */
    private boolean strikeFromTheSide(final LevelScenePlayer levelScenePlayer) {
        if (isWoodBlock()) {
            return bumpWoodBlockUp(levelScenePlayer);
        }
        if (isNoteBlock()) {
            revealIfHidden();
            bounceNoteBlockUp();
            dispenseTheRewardOnce(levelScenePlayer, ABOVE);
            getSoundPlayer().play(BLOCK);
            return true;
        }
        if (isCoinSubstituted()) {
            return false;
        }
        if (hasReward()) {
            hit(levelScenePlayer);
            return true;
        }
        smashBrick(levelScenePlayer);
        return false;
    }

    private boolean isNoteBlock() {
        return blockType.isAnyOf(NOTE_BLOCK_NO_REWARD, NOTE_BLOCK_WARP, NOTE_BLOCK_WITH_REWARD);
    }

    /**
     * A hidden block that stays in place once struck (a warp note block, a coin brick with coins left) shows itself.
     * Its look is baked into its cell before the bounce starts, as the bounce keeps the cell's pixels to put them back
     * when it ends.
     */
    private void revealIfHidden() {
        if (!invisible) {
            return;
        }
        invisible = false;
        final LevelSceneObjectAnimatorSingleTiled<Block> animator = getAnimator();
        animator.add(this);
        bakeTileToTexture(
            gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS),
            gameEngine.getLevelScene().getDimensions(),
            offset,
            animator.getCurrentFramePixels(this)
        );
        log.debug("{} revealed at {}x{}", blockType, offset.x(), offset.y());
    }

    private boolean isWoodBlock() {
        return blockType.isAnyOf(WOOD_BLOCK_NO_REWARD, WOOD_BLOCK_WITH_REWARD);
    }

    /** A wood block struck by a tail or a kicked shell bumps up, unless it is still bumping. */
    private boolean bumpWoodBlockUp(final LevelScenePlayer levelScenePlayer) {
        if (woodBlockBounceMotionManager.isBounceActiveAt(offset)) {
            return false;
        }
        woodBlockBounceMotionManager.spawnBumpUp(gameEngine, offset, colorVariant, getAnimator());
        dispenseTheRewardOnce(levelScenePlayer, ABOVE);
        getSoundPlayer().play(BLOCK);
        return true;
    }

    /**
     * A note or wood block that still holds its reward gives it up, and is the same block without a reward from then
     * on.
     */
    private void dispenseTheRewardOnce(
        final LevelScenePlayer levelScenePlayer,
        final RewardDispenseSide side
    ) {
        final BlockType spent = switch (blockType) {
            case NOTE_BLOCK_WITH_REWARD -> NOTE_BLOCK_NO_REWARD;
            case WOOD_BLOCK_WITH_REWARD -> WOOD_BLOCK_NO_REWARD;
            default -> null;
        };
        if (spent == null) {
            return;
        }
        if (reward != null) {
            dispenseReward(levelScenePlayer, side);
        }
        blockType = spent;
        type = Enum.valueOf(LevelObjectTypeSingleTiled.class, spent.name());
        reward = null;
    }

    private void bounceNoteBlockUp() {
        noteBlockBounceMotionManager.spawnBounceUp(
            gameEngine,
            offset,
            colorVariant,
            getAnimator(),
            blockType == NOTE_BLOCK_WARP
        );
    }

    private boolean isCoinSubstituted() {
        return blockType == BRICK_BLOCK_NO_REWARD && powerSwitchTimeWindow.isActive();
    }

    /**
     * The animator wearing this flavour's look. Exposed because {@link BreakableBrickCapabilities} has to retire this
     * tile from whichever animator paints it.
     *
     * @return the animator this block is registered with
     */
    @Override
    public LevelSceneObjectAnimatorSingleTiled<Block> getAnimator() {
        return switch (blockType) {
            case QUESTION_BLOCK, QUESTION_SWITCH_BLOCK_SPAWNER -> questionBlockAnimator;
            case NOTE_BLOCK_NO_REWARD, NOTE_BLOCK_WITH_REWARD -> noteBlockAnimator;
            case NOTE_BLOCK_WARP -> warpNoteBlockAnimator;
            case BRICK_BLOCK_NO_REWARD, BRICK_BLOCK_WITH_REWARD, BRICK_SWITCH_BLOCK_SPAWNER -> brickBlockAnimator;
            case WOOD_BLOCK_NO_REWARD, WOOD_BLOCK_WITH_REWARD -> woodBlockAnimator;
        };
    }
}
