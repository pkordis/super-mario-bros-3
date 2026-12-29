package house.x1337.app.smb3.game.object.level.block.motion;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.shader.VarType;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.object.level.block.animation.WoodBlockBounceAnimation;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.texture.image.ColorSpace.sRGB;
import static com.jme3.util.BufferUtils.createByteBuffer;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.LEFT;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.RIGHT;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A wood block the player runs into bumps away from them and pushes them back at 1 px a tick, strikes the enemies in
 * its way at the peak, and pushes the player back again as it ends if they are still against it. Struck by a tail or a
 * kicked shell, it bumps up and knocks what stands on it.
 */
class WoodBlockBounceMotionManagerTest {
    private static final int COLUMNS = 8;
    private static final int ROWS = 8;
    private static final Coordinates OFFSET = of(3, 4);
    private static final int BLOCK_LEFT = OFFSET.x() * TILE_SPRITE_SIZE;
    private static final int BLOCK_TOP = OFFSET.y() * TILE_SPRITE_SIZE;
    private static final int BOUNCE_TICKS = 12;
    private static final int PEAK_TICK = 7;
    private static final double TOLERANCE = 1e-9;

    private final WoodBlockBounceMotionManager manager = new WoodBlockBounceMotionManager();
    private final LevelSceneObjectAnimatorSingleTiled<?> animator = mock(LevelSceneObjectAnimatorSingleTiled.class);
    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();

    @SuppressWarnings("unchecked")
    private final ActiveObjectGrid<ActiveLevelObject> activeObjectGrid = mock(ActiveObjectGrid.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private Node rootNode;
    private GameEngine gameEngine;
    private LevelScenePlayer player;

    @BeforeEach
    void prepare() {
        rootNode = new Node("root");
        gameEngine = gameEngine();
        player = player();
        // The animations are prototype beans; the bean factory hands out real ones built from the same arguments
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(WoodBlockBounceAnimation.class), any(), any(), any()))
            .thenAnswer(invocation -> new WoodBlockBounceAnimation(
                invocation.getArgument(1),
                invocation.getArgument(2),
                invocation.getArgument(3)
            ));
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Bumped from the left, the player is pushed left at 1 px a tick, their speed replaced and DY kept")
    void aSideBumpPushesThePlayerBack() {
        // Prepare
        playerAt(BLOCK_LEFT - 14, 3.5, -2.0);
        runtimeState.setTo(JUMPING);

        // Execute
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, RIGHT);

        // Verify
        assertThat(position.getDX()).isCloseTo(-1.0, within(TOLERANCE));
        assertThat(position.getDY()).as("The vertical speed is untouched").isCloseTo(-2.0, within(TOLERANCE));
        assertThat(runtimeState.isInAir()).as("Still in the air").isTrue();
        verify(animator).pauseAt(OFFSET);
    }

    @Test
    @DisplayName("Bumped from the right, the player is pushed right at 1 px a tick")
    void aSideBumpFromTheRightPushesRight() {
        // Prepare
        playerAt(BLOCK_LEFT + 14, -2.5, 0);

        // Execute
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, LEFT);

        // Verify
        assertThat(position.getDX()).isCloseTo(1.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("The block moves sideways only, and is back in place at the end")
    void theSideBumpMovesOnX() {
        // Prepare
        playerAt(BLOCK_LEFT - 14, 0, 0);
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, RIGHT);
        final Spatial sprite = rootNode.getChild(0);
        final int[] displacements = {0, 0, 4, 7, 9, 10, 10, 9, 7, 4, 0};

        // Execute & Verify
        for (int tick = 0; tick < displacements.length; tick++) {
            tick();
            assertThat(sprite.getLocalTranslation().getX())
                .as("Displacement after tick %d", tick + 1)
                .isEqualTo(OFFSET.x() + (float) displacements[tick] / TILE_SPRITE_SIZE);
            assertThat(sprite.getLocalTranslation().getY()).isEqualTo((float) (ROWS - 1 - OFFSET.y()));
        }
        tick();
        assertThat(rootNode.getChildren()).as("The moving block is gone").isEmpty();
        verify(animator).resumeAt(OFFSET);
        assertThat(manager.isBounceActiveAt(OFFSET)).isFalse();
    }

    @Test
    @DisplayName("At the peak, the enemies in a 16 x 16 box 10 px past the block are struck as by a tail, once")
    void thePeakStrikesTheEnemiesInTheWay() {
        // Prepare
        playerAt(BLOCK_LEFT + 14, 0, 0);
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, LEFT);
        final AxisAlignedBoundingBox struck = new AxisAlignedBoundingBox(
            BLOCK_LEFT - 10,
            BLOCK_TOP,
            BLOCK_LEFT + 6,
            BLOCK_TOP + TILE_SPRITE_SIZE
        );

        // Execute & Verify
        for (int tick = 1; tick <= BOUNCE_TICKS; tick++) {
            tick();
            verify(activeObjectGrid, times(tick >= PEAK_TICK ? 1 : 0)).resolveTailAttack(any(), any());
        }
        verify(activeObjectGrid).resolveTailAttack(player, struck);
    }

    @Test
    @DisplayName("A player still against the block as it ends is pushed back again and drawn to their tile's edge")
    void aPlayerStillAgainstItIsPushedAgain() {
        // Prepare
        playerAt(BLOCK_LEFT - 14, 0, 0);
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, RIGHT);
        for (int tick = 1; tick < BOUNCE_TICKS; tick++) {
            tick();
        }
        playerAt(BLOCK_LEFT - 13, 0.5, 0);

        // Execute
        tick();

        // Verify
        assertThat(position.getDX()).isCloseTo(-1.0, within(TOLERANCE));
        assertThat(position.getX())
            .as("From the left half of its column, the player goes to the column's first pixel")
            .isCloseTo(BLOCK_LEFT - TILE_SPRITE_SIZE, within(TOLERANCE));
    }

    @Test
    @DisplayName("A player who got clear of the block as it ends is left alone")
    void aPlayerClearOfItIsLeftAlone() {
        // Prepare
        playerAt(BLOCK_LEFT - 14, 0, 0);
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, RIGHT);
        for (int tick = 1; tick < BOUNCE_TICKS; tick++) {
            tick();
        }
        playerAt(BLOCK_LEFT - 24, -0.25, 0);

        // Execute
        tick();

        // Verify
        assertThat(position.getDX()).isCloseTo(-0.25, within(TOLERANCE));
        assertThat(position.getX()).isCloseTo(BLOCK_LEFT - 24, within(TOLERANCE));
    }

    @Test
    @DisplayName("A bump up, from a tail or a shell, knocks what stands on the block; a sideways bump does not")
    void onlyABumpUpKnocks() {
        // Prepare
        final Coordinates beside = of(OFFSET.x() + 2, OFFSET.y());
        manager.spawnBumpUp(gameEngine, OFFSET, ColorVariant.DEFAULT, animator);
        manager.spawnSideBump(gameEngine, beside, ColorVariant.DEFAULT, animator, player, RIGHT);

        // Execute & Verify
        for (int tick = 1; tick <= BOUNCE_TICKS; tick++) {
            assertThat(manager.isBlockBumpActiveAt(OFFSET)).as("Knocking before tick %d", tick).isTrue();
            assertThat(manager.isBlockBumpActiveAt(beside)).as("Not knocking before tick %d", tick).isFalse();
            manager.update();
        }
        manager.postCollision();
        assertThat(manager.isBlockBumpActiveAt(OFFSET)).isFalse();
        verify(activeObjectGrid, times(1)).resolveTailAttack(any(), any());
    }

    @Test
    @DisplayName("A block already bumping does not start over")
    void aBumpingBlockDoesNotRestart() {
        // Prepare
        playerAt(BLOCK_LEFT - 14, 0, 0);
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, RIGHT);
        tick();

        // Execute
        manager.spawnBumpUp(gameEngine, OFFSET, ColorVariant.DEFAULT, animator);

        // Verify
        assertThat(rootNode.getChildren()).as("One moving block").hasSize(1);
        assertThat(manager.isBlockBumpActiveAt(OFFSET)).as("Still the sideways bump").isFalse();
    }

    @Test
    @DisplayName("Restarting the level drops the bumps and pushes nobody")
    void resetDropsTheBumps() {
        // Prepare
        playerAt(BLOCK_LEFT - 14, 0, 0);
        manager.spawnSideBump(gameEngine, OFFSET, ColorVariant.DEFAULT, animator, player, RIGHT);
        tick();

        // Execute
        manager.reset();

        // Verify
        assertThat(rootNode.getChildren()).isEmpty();
        assertThat(manager.isBounceActiveAt(OFFSET)).isFalse();
        verify(animator).resumeAt(OFFSET);
        verify(activeObjectGrid, never()).resolveTailAttack(any(), any());
    }

    @Test
    @DisplayName("It updates after every other manager, so the enemies are in the grid when the peak strikes")
    void itUpdatesLast() {
        // Prepare & Execute & Verify
        assertThat(manager.updatesLast()).isTrue();
    }

    /** One engine step, as far as the manager sees it. */
    private void tick() {
        manager.update();
        manager.postCollision();
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private void playerAt(final double x, final double dx, final double dy) {
        position.setX(x);
        position.setY(BLOCK_TOP - 16);
        position.setDX(dx);
        position.setDY(dy);
    }

    private LevelScenePlayer player() {
        final LevelScenePlayer levelScenePlayer = mock(LevelScenePlayer.class);
        when(levelScenePlayer.getPosition()).thenReturn(position);
        when(levelScenePlayer.getRuntimeState()).thenReturn(runtimeState);
        when(levelScenePlayer.getGameEngine()).thenReturn(gameEngine);
        when(levelScenePlayer.getObjectCollisionBounds()).thenAnswer(invocation -> new AxisAlignedBoundingBox(
            position.getX() + 3,
            position.getY() + 5,
            position.getX() + 13,
            position.getY() + 30
        ));
        doCallRealMethod().when(levelScenePlayer).pushOffBumpedBlockSide(any(BlockBounceDirection.class));
        doCallRealMethod().when(levelScenePlayer).alignToTheTileEdge();
        return levelScenePlayer;
    }

    private GameEngine gameEngine() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        final Geometry bakedLayerGeometry = bakedLayerGeometry();
        final GameEngine engine = mock(GameEngine.class);
        when(engine.getScreenPixelGrid()).thenReturn(new ScreenPixelGrid());
        when(engine.getRootNode()).thenReturn(rootNode);
        when(engine.getAssetManager()).thenReturn(new DesktopAssetManager(true));
        when(engine.getLevelScene()).thenReturn(levelScene);
        when(engine.getLayerGeometry(INTERACTIVE_OBJECTS)).thenReturn(bakedLayerGeometry);
        when(engine.getActiveObjectGrid()).thenReturn(activeObjectGrid);
        return engine;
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
