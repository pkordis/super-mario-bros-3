package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.PortalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.game.engine.LevelRunStart.carryOver;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static java.util.concurrent.TimeUnit.NANOSECONDS;

/**
 * Takes the player from the portal it went into, a pipe, a door or a warp note block, to the one that portal is linked
 * to.
 *
 * <ol>
 *   <li>The screen fades out.</li>
 *   <li>On the engine frame after it is black, the destination scene replaces the current one, unless the link stays
 *   inside the scene.</li>
 *   <li>The player starts coming out of the linked portal, with the camera on it: out of its pipe for a pipe portal,
 *   rising out of the ground below it for a warp portal, standing in it for a door. The active objects in the view
 *   are shown, standing still.</li>
 *   <li>The screen fades in. The exit plays out once it has.</li>
 * </ol>
 */
@Slf4j
@Prototype
@RequiredArgsConstructor
public final class PortalTransit implements PortalLinkRulesAware {
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger generation = new AtomicInteger();

    private final GameEngine gameEngine;
    private final PortalService portalService;
    private final LevelSceneService levelSceneService;
    private final FadingEngine fadingEngine;
    private final LevelSceneHost host;

    public void onPortalTransitRequested(final PortalTransitRequestedEvent event) {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        final Optional<Portal> destination = findDestinationOrNone(event.getPortalId());
        if (destination.isEmpty()) {
            running.set(false);
            host.requestLevelSceneRestart();
            return;
        }
        final int trip = generation.get();
        fadingEngine.fadeOut(STANDARD, () -> gameEngine.enqueue(() -> arrive(destination.get(), trip)));
    }

    public void cancel() {
        if (running.getAndSet(false)) {
            generation.incrementAndGet();
            fadingEngine.reset();
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    private Optional<Portal> findDestinationOrNone(final String enteredId) {
        try {
            return findDestination(enteredId);
        } catch (final RuntimeException e) {
            log.error("Could not look up where portal {} leads; restarting the level", enteredId, e);
            return Optional.empty();
        }
    }

    private Optional<Portal> findDestination(final String enteredId) {
        if (enteredId == null) {
            return Optional.empty();
        }
        final Optional<Portal> entered = portalService.findById(enteredId);
        final Optional<Portal> linked = entered
            .map(Portal::getLinksToId)
            .flatMap(portalService::findById);
        return destinationOf(entered.orElse(null), linked.orElse(null));
    }

    private void arrive(final Portal destination, final int trip) {
        if (trip != generation.get()) {
            return;
        }
        try {
            if (!isInCurrentScene(destination) && !swapTo(destination)) {
                return;
            }
            currentPlayer().ifPresent(player -> {
                if (destination.getVirtualObjectType() == DOOR) {
                    player.beginDoorArrival(destination);
                    player.centreVerticalScrollOn(destination);
                } else if (arrivesThroughAPipe(destination)) {
                    player.beginPipeExit(destination);
                    player.centreVerticalScrollOn(destination);
                } else {
                    player.beginWarpArrival(destination);
                }
            });
            gameEngine.showActiveObjectsInViewThisFrame();
            fadingEngine.fadeIn(STANDARD, () -> running.set(false));
        } catch (final RuntimeException e) {
            log.error("Pipe trip to portal {} failed; restarting the level", destination.getId(), e);
            giveUp();
        }
    }

    /** A portal saved without a virtual object type predates the warp portals, so it is a pipe's. */
    private boolean arrivesThroughAPipe(final Portal destination) {
        final VirtualObjectType type = destination.getVirtualObjectType();
        return type == null || type.isPipe();
    }

    private boolean isInCurrentScene(final Portal destination) {
        final LevelScene current = gameEngine.getLevelScene();
        return current != null && Objects.equals(destination.getLevelSceneId(), current.getId());
    }

    private boolean swapTo(final Portal destination) {
        final long started = System.nanoTime();
        final Optional<LevelScene> scene = Optional.ofNullable(destination.getLevelSceneId())
            .flatMap(levelSceneService::findById);
        final long loaded = System.nanoTime();
        if (scene.isEmpty()) {
            log.warn(
                "Portal {} links into scene {}, which is not saved; restarting the level",
                destination.getId(),
                destination.getLevelSceneId()
            );
            giveUp();
            return false;
        }
        final PlayerMode mode = currentPlayer().map(LevelScenePlayer::getMode).orElse(SHRUNK);
        host.swapLevelScene(scene.get(), carryOver(mode));
        log.info(
            "Pipe trip into scene {}: loaded in {} ms, built in {} ms",
            destination.getLevelSceneId(),
            NANOSECONDS.toMillis(loaded - started),
            NANOSECONDS.toMillis(System.nanoTime() - loaded)
        );
        return true;
    }

    private void giveUp() {
        running.set(false);
        fadingEngine.fadeIn(STANDARD, null);
        host.requestLevelSceneRestart();
    }

    private Optional<LevelScenePlayer> currentPlayer() {
        return gameEngine.getAllPlayers()
            .stream()
            .filter(LevelScenePlayer.class::isInstance)
            .map(LevelScenePlayer.class::cast)
            .findFirst();
    }
}
