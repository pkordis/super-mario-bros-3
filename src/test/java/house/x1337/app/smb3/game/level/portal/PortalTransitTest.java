package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.PortalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.IN_AND_OUT;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_HORIZONTAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.game.engine.LevelRunStart.carryOver;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * A pipe trip: fade out, switch to the linked portal's scene on the engine frame after the screen is black, start the
 * exit with the camera on it, fade in. Without a destination the level restarts as R restarts it.
 */
class PortalTransitTest {
    private static final String SCENE_A = "scene-a";
    private static final String SCENE_B = "scene-b";

    private final List<Runnable> engineQueue = new ArrayList<>();
    private final List<Player> players = new ArrayList<>();

    private GameEngine gameEngine;
    private PortalService portalService;
    private LevelSceneService levelSceneService;
    private FadingEngine fadingEngine;
    private LevelSceneHost host;
    private LevelScenePlayer currentPlayer;
    private LevelScenePlayer arrivingPlayer;
    private PortalTransit transit;

    @BeforeEach
    void prepare() {
        gameEngine = mock(GameEngine.class);
        portalService = mock(PortalService.class);
        levelSceneService = mock(LevelSceneService.class);
        fadingEngine = mock(FadingEngine.class);
        host = mock(LevelSceneHost.class);
        currentPlayer = mock(LevelScenePlayer.class);
        arrivingPlayer = mock(LevelScenePlayer.class);
        when(currentPlayer.getMode()).thenReturn(RACCOON);
        players.add(currentPlayer);
        final LevelScene current = mock(LevelScene.class);
        when(current.getId()).thenReturn(SCENE_A);
        when(gameEngine.getLevelScene()).thenReturn(current);
        when(gameEngine.getAllPlayers()).thenReturn(players);
        doAnswer(invocation -> engineQueue.add(invocation.getArgument(0)))
            .when(gameEngine)
            .enqueue(any(Runnable.class));
        doAnswer(invocation -> {
            players.clear();
            players.add(arrivingPlayer);
            return null;
        }).when(host).swapLevelScene(any(), any());
        when(portalService.findById(anyString())).thenReturn(Optional.empty());
        transit = new PortalTransit(gameEngine, portalService, levelSceneService, fadingEngine, host);
    }

    @Test
    @DisplayName("An unlinked portal restarts the level, with no fade")
    void anUnlinkedPortalRestarts() {
        // Prepare
        stored(portal("in-1", IN, SCENE_A, null));

        // Execute
        transit.onPortalTransitRequested(request("in-1"));

        // Verify
        verify(host).requestLevelSceneRestart();
        verifyNoInteractions(fadingEngine);
        assertThat(transit.isRunning()).isFalse();
    }

    @Test
    @DisplayName("A portal linked to one that cannot be come out of restarts the level, with no fade")
    void aLinkToAnInPortalRestarts() {
        // Prepare
        stored(portal("in-1", IN_AND_OUT, SCENE_A, "in-2"));
        stored(portal("in-2", IN, SCENE_B, "in-1"));

        // Execute
        transit.onPortalTransitRequested(request("in-1"));

        // Verify
        verify(host).requestLevelSceneRestart();
        verifyNoInteractions(fadingEngine);
    }

    @Test
    @DisplayName("A portal that is not saved restarts the level, with no fade")
    void aMissingPortalRestarts() {
        // Execute
        transit.onPortalTransitRequested(request("never-saved"));

        // Verify
        verify(host).requestLevelSceneRestart();
        verifyNoInteractions(fadingEngine);
    }

    @Test
    @DisplayName("A linked exit in another scene fades out, then on the next frame swaps, exits, centres and fades in")
    void aLinkedExitInAnotherScene() {
        // Prepare
        final Portal exit = linkedPair(SCENE_B);
        final LevelScene destination = mock(LevelScene.class);
        when(levelSceneService.findById(SCENE_B)).thenReturn(Optional.of(destination));

        // Execute
        transit.onPortalTransitRequested(request("in-1"));

        // Verify - only the fade so far
        final Runnable faded = fadedOut();
        verify(host, never()).swapLevelScene(any(), any());

        // Execute - the screen is black
        faded.run();

        // Verify - queued for the engine's next frame, not run inside the fade's tick
        assertThat(engineQueue).hasSize(1);
        verify(host, never()).swapLevelScene(any(), any());

        // Execute - the engine's next frame
        runEngineQueue();

        // Verify
        final InOrder inOrder = inOrder(fadingEngine, host, arrivingPlayer, gameEngine);
        inOrder.verify(host).swapLevelScene(destination, carryOver(RACCOON));
        inOrder.verify(arrivingPlayer).beginPipeExit(exit);
        inOrder.verify(arrivingPlayer).centreVerticalScrollOn(exit);
        inOrder.verify(gameEngine).showActiveObjectsInViewThisFrame();
        inOrder.verify(fadingEngine).fadeIn(eq(STANDARD), any());
        verify(currentPlayer, never()).beginPipeExit(any());
        verify(host, never()).requestLevelSceneRestart();
        assertThat(transit.isRunning()).as("Until the fade-in ends").isTrue();
    }

    @Test
    @DisplayName("A linked exit in the same scene moves the current player without rebuilding anything")
    void aLinkedExitInTheSameScene() {
        // Prepare
        final Portal exit = linkedPair(SCENE_A);

        // Execute
        transit.onPortalTransitRequested(request("in-1"));
        fadedOut().run();
        runEngineQueue();

        // Verify
        verify(host, never()).swapLevelScene(any(), any());
        verifyNoInteractions(levelSceneService);
        final InOrder inOrder = inOrder(currentPlayer, fadingEngine, gameEngine);
        inOrder.verify(currentPlayer).beginPipeExit(exit);
        inOrder.verify(currentPlayer).centreVerticalScrollOn(exit);
        inOrder.verify(gameEngine).showActiveObjectsInViewThisFrame();
        inOrder.verify(fadingEngine).fadeIn(eq(STANDARD), any());
    }

    @Test
    @DisplayName("A destination scene that is not saved fades back in and restarts the level")
    void aMissingDestinationSceneRestarts() {
        // Prepare
        linkedPair(SCENE_B);
        when(levelSceneService.findById(SCENE_B)).thenReturn(Optional.empty());

        // Execute
        transit.onPortalTransitRequested(request("in-1"));
        fadedOut().run();
        runEngineQueue();

        // Verify
        final InOrder inOrder = inOrder(fadingEngine, host);
        inOrder.verify(fadingEngine).fadeIn(eq(STANDARD), isNull());
        inOrder.verify(host).requestLevelSceneRestart();
        verify(host, never()).swapLevelScene(any(), any());
        verify(currentPlayer, never()).beginPipeExit(any());
        assertThat(transit.isRunning()).isFalse();
    }

    @Test
    @DisplayName("A second request during a trip is ignored, and the next one after the fade-in is honoured")
    void aSecondRequestDuringATripIsIgnored() {
        // Prepare
        linkedPair(SCENE_A);

        // Execute
        transit.onPortalTransitRequested(request("in-1"));
        transit.onPortalTransitRequested(request("in-1"));

        // Verify
        verify(fadingEngine, times(1)).fadeOut(eq(STANDARD), any());

        // Execute - the trip plays out to the end of the fade-in
        fadedOut().run();
        runEngineQueue();
        final ArgumentCaptor<Runnable> fadedIn = ArgumentCaptor.forClass(Runnable.class);
        verify(fadingEngine).fadeIn(eq(STANDARD), fadedIn.capture());
        fadedIn.getValue().run();
        transit.onPortalTransitRequested(request("in-1"));

        // Verify
        verify(fadingEngine, times(2)).fadeOut(eq(STANDARD), any());
    }

    @Test
    @DisplayName("A trip cancelled by a restart shows the screen again and never arrives")
    void aCancelledTripNeverArrives() {
        // Prepare
        linkedPair(SCENE_A);
        transit.onPortalTransitRequested(request("in-1"));
        final Runnable faded = fadedOut();

        // Execute
        transit.cancel();
        faded.run();
        runEngineQueue();

        // Verify
        verify(fadingEngine).reset();
        verify(currentPlayer, never()).beginPipeExit(any());
        verify(fadingEngine, never()).fadeIn(any(), any());
        assertThat(transit.isRunning()).isFalse();
    }

    @Test
    @DisplayName("A trip to a warp portal brings the player up out of the ground below it, not out of a pipe")
    void aTripToAWarpPortalArrivesByTheRise() {
        // Prepare - a pipe going in, a warp portal coming out
        stored(portal("in-1", IN, SCENE_A, "out-1"));
        final Portal exit = stored(portal("out-1", OUT, SCENE_A, "in-1", PORTAL_WARP));

        // Execute
        transit.onPortalTransitRequested(request("in-1"));
        fadedOut().run();
        runEngineQueue();

        // Verify
        final InOrder inOrder = inOrder(currentPlayer, fadingEngine, gameEngine);
        inOrder.verify(currentPlayer).beginWarpArrival(exit);
        inOrder.verify(gameEngine).showActiveObjectsInViewThisFrame();
        inOrder.verify(fadingEngine).fadeIn(eq(STANDARD), any());
        verify(currentPlayer, never()).beginPipeExit(any());
        verify(currentPlayer, never()).centreVerticalScrollOn(any());
    }

    @Test
    @DisplayName("A trip to a door stands the player in it, with the camera on it, not out of a pipe")
    void aTripToADoorStandsThePlayerInIt() {
        // Prepare
        stored(portal("door-in", IN, SCENE_A, "door-out", DOOR));
        final Portal exit = stored(portal("door-out", OUT, SCENE_A, "door-in", DOOR));

        // Execute
        transit.onPortalTransitRequested(request("door-in"));
        fadedOut().run();
        runEngineQueue();

        // Verify
        final InOrder inOrder = inOrder(currentPlayer, fadingEngine, gameEngine);
        inOrder.verify(currentPlayer).beginDoorArrival(exit);
        inOrder.verify(currentPlayer).centreVerticalScrollOn(exit);
        inOrder.verify(fadingEngine).fadeIn(eq(STANDARD), any());
        verify(currentPlayer, never()).beginPipeExit(any());
        verify(currentPlayer, never()).beginWarpArrival(any());
    }

    @Test
    @DisplayName("A trip from a warp note block to a pipe portal comes out of the pipe")
    void aTripFromAWarpBlockToAPipeArrivesThroughThePipe() {
        // Prepare
        stored(portal("warp-1", IN, SCENE_A, "out-1", PORTAL_WARP));
        final Portal exit = stored(portal("out-1", OUT, SCENE_A, "warp-1", PORTAL_HORIZONTAL));

        // Execute
        transit.onPortalTransitRequested(request("warp-1"));
        fadedOut().run();
        runEngineQueue();

        // Verify
        verify(currentPlayer).beginPipeExit(exit);
        verify(currentPlayer).centreVerticalScrollOn(exit);
        verify(currentPlayer, never()).beginWarpArrival(any());
    }

    @Test
    @DisplayName("A warp note block without a portal restarts the level, with no fade")
    void aWarpWithoutAPortalRestarts() {
        // Execute
        transit.onPortalTransitRequested(PortalTransitRequestedEvent.builder().inputHandlerId("handler-1").build());

        // Verify
        verify(host).requestLevelSceneRestart();
        verifyNoInteractions(fadingEngine);
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    /** Stores IN portal {@code in-1} in scene A, linked both ways to OUT portal {@code out-1} in the given scene. */
    private Portal linkedPair(final String exitSceneId) {
        stored(portal("in-1", IN, SCENE_A, "out-1"));
        return stored(portal("out-1", OUT, exitSceneId, "in-1"));
    }

    private Portal stored(final Portal portal) {
        when(portalService.findById(portal.getId())).thenReturn(Optional.of(portal));
        return portal;
    }

    private Runnable fadedOut() {
        final ArgumentCaptor<Runnable> onBlack = ArgumentCaptor.forClass(Runnable.class);
        verify(fadingEngine).fadeOut(eq(STANDARD), onBlack.capture());
        return onBlack.getValue();
    }

    private static Portal portal(
        final String id,
        final PortalType type,
        final String levelSceneId,
        final String linksToId
    ) {
        return Portal.builder().id(id).type(type).levelSceneId(levelSceneId).linksToId(linksToId).build();
    }

    private Portal portal(
        final String id,
        final PortalType type,
        final String levelSceneId,
        final String linksToId,
        final VirtualObjectType virtualObjectType
    ) {
        final Portal portal = portal(id, type, levelSceneId, linksToId);
        portal.setVirtualObjectType(virtualObjectType);
        return portal;
    }

    private static PortalTransitRequestedEvent request(final String portalId) {
        return PortalTransitRequestedEvent.builder().portalId(portalId).inputHandlerId("handler-1").build();
    }

    /** Runs what the engine would run at the start of its next frame. */
    private void runEngineQueue() {
        final List<Runnable> tasks = new ArrayList<>(engineQueue);
        engineQueue.clear();
        tasks.forEach(Runnable::run);
    }
}
