package house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.motion.MiniGoombaMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.animator.ParaGoombaAnimator;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable.DispenserPhase;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable.DispenserPhase.DROP_MINI_GOOMBAS;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable.DispenserPhase.FLUTTER_DOWN;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable.DispenserPhase.FLY_ABOVE_PLAYER;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Para-Goomba that dispenses mini-goombas: it flutters down, flies up above the player, hangs there dropping
 * them, and flutters down again. See kb/mini-goomba.md.
 */
class ParaGoombaDispenserTest {
    private static final int COLUMNS = 40;
    private static final int ROWS = 20;
    private static final int FLOOR_ROW = 16;
    private static final int REST_ROW = FLOOR_ROW - 1;
    private static final double REST_ROW_PIXEL_Y = REST_ROW * (double) TILE_SPRITE_SIZE;
    private static final int START_COLUMN = 10;
    private static final int PHASE_TICKS = 128;
    private static final int REFACE_PERIOD_TICKS = 64;
    private static final int ABOVE_THE_PLAYER_PIXELS = 56;
    private static final double PLAYER_FAR_RIGHT_X = 36 * (double) TILE_SPRITE_SIZE;

    private final MiniGoombaMotionManager miniGoombaMotionManager = mock(MiniGoombaMotionManager.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private StaticEnvironmentCollisionGrid collisionGrid;
    private GameEngine gameEngine;
    private PlayerRuntimeState playerRuntimeState;
    private final Set<Integer> solidRows = new HashSet<>();
    private final Set<Integer> solidColumns = new HashSet<>();

    @BeforeEach
    void prepare() {
        solidRows.add(FLOOR_ROW);
        collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
        when(collisionGrid.isGroundSolidTile(any())).thenAnswer(invocation -> isSolid(invocation.getArgument(0)));
        when(collisionGrid.isWallOrCeilingSolidTile(any()))
            .thenAnswer(invocation -> isSolid(invocation.getArgument(0)));
        givenPlayerAt(PLAYER_FAR_RIGHT_X, REST_ROW_PIXEL_Y);

        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);

        final ParaGoombaAnimator animator = mock(ParaGoombaAnimator.class);
        when(animator.walkFrameCount(any())).thenReturn(2);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(ParaGoombaAnimator.class))
            .thenReturn(animator);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(MiniGoombaMotionManager.class))
            .thenReturn(miniGoombaMotionManager);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The flag is read from the text the editor stores as well as from a boolean, and defaults to off")
    void theFlagMakesItADispenser() {
        // Prepare
        final ParaGoomba fromText = new ParaGoomba(gameEngine, of(START_COLUMN, REST_ROW));
        final ParaGoomba fromBoolean = new ParaGoomba(gameEngine, of(START_COLUMN, REST_ROW));
        final ParaGoomba plain = new ParaGoomba(gameEngine, of(START_COLUMN, REST_ROW));

        // Execute
        fromText.configure(new LevelObjectData(Map.of("miniGoombaDispenser", "true")));
        fromBoolean.configure(new LevelObjectData(Map.of("miniGoombaDispenser", true)));
        plain.configure(new LevelObjectData(Map.of()));

        // Verify
        assertThat(fromText.isMiniGoombaDispenser()).as("Text").isTrue();
        assertThat(fromBoolean.isMiniGoombaDispenser()).as("Boolean").isTrue();
        assertThat(plain.isMiniGoombaDispenser()).as("Absent").isFalse();
    }

    @Test
    @DisplayName("Fluttering down it falls by a net 1 a frame, a gentler fall than the hopping Para-Goomba's")
    void flutteringDownIsSlow() {
        // Prepare
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, 0);

        // Execute
        tick(dispenser, 10);

        // Verify
        assertThat(dispenser.getVelocity().y()).isEqualTo(10);
        assertThat(dispenser.getDispenserPhase()).isEqualTo(FLUTTER_DOWN);
    }

    @Test
    @DisplayName("Fluttering down, a tick that meets a wall on a grounded re-face beat turns it to the player first, "
        + "then away from the wall")
    void theWallTurnComesAfterTheGroundedReface() {
        // Prepare - flush against a wall on its left and walking into it, the player beyond the wall, and the next
        // tick on the re-face beat. The wait left keeps it fluttering on that tick.
        solidColumns.add(START_COLUMN - 1);
        givenPlayerAt(TILE_SPRITE_SIZE, REST_ROW_PIXEL_Y);
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);
        dispenser.setDispenserClock(REFACE_PERIOD_TICKS - 1);
        dispenser.setDispenserTimer(PHASE_TICKS);

        // Execute
        tick(dispenser, 1);

        // Verify
        assertThat(dispenser.isGroundContact()).as("A grounded tick").isTrue();
        assertThat(dispenser.isWallContact()).as("That met the wall").isTrue();
        assertThat(dispenser.isFacingRight()).as("Ends facing away from the player beyond the wall").isTrue();
        assertThat(dispenser.getDispenserPhase()).as("Still fluttering").isEqualTo(FLUTTER_DOWN);
    }

    @Test
    @DisplayName("Once it has landed, with no wait left, it sets off to fly above the player")
    void landingSendsItFlying() {
        // Prepare
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);

        // Execute
        tick(dispenser, 1);

        // Verify
        assertThat(dispenser.getDispenserPhase()).isEqualTo(FLY_ABOVE_PLAYER);
    }

    @Test
    @DisplayName("It climbs 2 px a frame, through the level, until 56 px above the player, and stops there")
    void itClimbsAboveThePlayer() {
        // Prepare - a ceiling in its way, which it ignores
        solidRows.add(REST_ROW - 2);
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);
        tick(dispenser, 1);

        // Execute
        tick(dispenser, 3);

        // Verify
        assertThat(dispenser.getPosition().y())
            .as("2 px a frame")
            .isEqualTo(REST_ROW_PIXEL_Y - 6);

        // Execute
        tickUntilPhase(dispenser, DROP_MINI_GOOMBAS, 200);

        // Verify - it overshoots the 56 px by the slowing down, which is 15 px at most
        final double above = REST_ROW_PIXEL_Y - dispenser.getPosition().y();
        assertThat(above).as("Above the player").isBetween((double) ABOVE_THE_PLAYER_PIXELS, 56d + 16);
        assertThat(dispenser.getVelocity().y()).as("Stopped climbing").isZero();
    }

    @Test
    @DisplayName("Hanging above the player it drops four mini-goombas, one every 32 ticks, then flutters down again")
    void itDropsFourOverOneHundredTwentyEightTicks() {
        // Prepare
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);
        tickUntilPhase(dispenser, DROP_MINI_GOOMBAS, 200);

        // Execute
        tick(dispenser, PHASE_TICKS);

        // Verify
        final ArgumentCaptor<PixelPosition> origins = ArgumentCaptor.forClass(PixelPosition.class);
        verify(miniGoombaMotionManager, times(4)).spawn(any(), origins.capture(), any());
        assertThat(dispenser.getDispenserPhase()).as("Back to fluttering").isEqualTo(FLUTTER_DOWN);
        assertThat(origins.getAllValues())
            .as("Dropped 4 px right and 4 px below where it hung, 32 ticks apart")
            .hasSize(4);
    }

    @Test
    @DisplayName("It drops only as many as the player has room for: 4 minus those already clinging")
    void itDropsOnlyWhatThePlayerHasRoomFor() {
        // Prepare - two already cling
        playerRuntimeState.setMiniGoombasClinging(2);
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);
        tickUntilPhase(dispenser, DROP_MINI_GOOMBAS, 200);

        // Execute
        tick(dispenser, PHASE_TICKS);

        // Verify
        verify(miniGoombaMotionManager, times(2)).spawn(any(), any(), any());
    }

    @Test
    @DisplayName("It drops none when four already cling")
    void itDropsNoneWhenTheyAreFull() {
        // Prepare
        playerRuntimeState.setMiniGoombasClinging(4);
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);
        tickUntilPhase(dispenser, DROP_MINI_GOOMBAS, 200);

        // Execute
        tick(dispenser, PHASE_TICKS);

        // Verify
        verify(miniGoombaMotionManager, times(0)).spawn(any(), any(), any());
    }

    @Test
    @DisplayName("Dropping, it bobs up and down at 8, 16 ticks each way, and speeds up towards the player")
    void itBobsAndChasesWhileDropping() {
        // Prepare
        final ParaGoomba dispenser = dispenserAt(START_COLUMN, REST_ROW);
        tickUntilPhase(dispenser, DROP_MINI_GOOMBAS, 200);

        // Execute
        final Set<Integer> bobs = new HashSet<>();
        int changes = 0;
        int previous = 0;
        for (int tick = 0; tick < PHASE_TICKS; tick++) {
            tick(dispenser, 1);
            final int bob = dispenser.getVelocity().y();
            bobs.add(bob);
            if (bob != previous) {
                changes++;
            }
            previous = bob;
        }

        // Verify
        assertThat(bobs).as("Bobbing up and down at 8").containsExactlyInAnyOrder(8, -8);
        assertThat(changes).as("A change every 16 ticks: 8 halves, the first being the start").isBetween(7, 9);
        assertThat(dispenser.getVelocity().x()).as("Speeds up to its limit towards the player").isEqualTo(20);
    }

    private ParaGoomba dispenserAt(final int column, final int row) {
        final ParaGoomba dispenser = new ParaGoomba(gameEngine, of(column, row));
        dispenser.init();
        dispenser.configure(new LevelObjectData(Map.of("miniGoombaDispenser", "true")));
        dispenser.faceClosestPlayer();
        return dispenser;
    }

    private void tick(final ParaGoomba paraGoomba, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            paraGoomba.motionUpdate();
        }
    }

    private void tickUntilPhase(
        final ParaGoomba paraGoomba,
        final DispenserPhase phase,
        final int limit
    ) {
        for (int tick = 0; tick < limit && paraGoomba.getDispenserPhase() != phase; tick++) {
            paraGoomba.motionUpdate();
        }
        assertThat(paraGoomba.getDispenserPhase()).as("Reached " + phase).isEqualTo(phase);
    }

    private void givenPlayerAt(final double x, final double y) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(x);
        position.setY(y);
        playerRuntimeState = new PlayerRuntimeState();
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(playerRuntimeState);
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.of(player));
    }

    private boolean isSolid(final Coordinates cell) {
        return solidRows.contains(cell.y()) || solidColumns.contains(cell.x());
    }
}
