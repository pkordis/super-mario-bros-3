package house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObjectMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.BACKGROUND;

/**
 * Drives the mini-goombas: it moves them, lets the ones that fall past a player take hold, and each tick tells every
 * player how many cling to them. See kb/mini-goomba.md.
 */
@Getter
@Singleton
@RequiredArgsConstructor
public final class MiniGoombaMotionManager implements ActiveLevelObjectMotionManager<MiniGoomba> {
    public static final int MAX_CLINGING = 4;

    private final Class<MiniGoomba> type = MiniGoomba.class;
    private final List<MiniGoomba> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();

    /** Drops a Mini-Goomba from {@code origin}, in {@code colorVariant}, the look of the enemy that drops it. */
    public void spawn(
        final GameEngine gameEngine,
        final PixelPosition origin,
        final ColorVariant colorVariant
    ) {
        final MiniGoomba miniGoomba = getBean(MiniGoomba.class, gameEngine);
        miniGoomba.setColorVariant(colorVariant);
        miniGoomba.dropFrom(origin);
        miniGoomba.spawnIntoScene();
        activeInstances.add(miniGoomba);
    }

    @Override
    public void update() {
        if (activeInstances.isEmpty()) {
            return;
        }
        final GameEngine gameEngine = activeInstances.getFirst().getGameEngine();
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        final List<LevelScenePlayer> players = levelScenePlayers(gameEngine);
        final Iterator<MiniGoomba> iterator = activeInstances.iterator();
        while (iterator.hasNext()) {
            final MiniGoomba miniGoomba = iterator.next();
            shakeOffWhenTheHostCannotBeClungTo(miniGoomba);
            miniGoomba.advance(gameEngine.getLevelFrameCounter().getTicks());
            miniGoomba.positionSprite();
            if (miniGoomba.isFalling()) {
                players.stream()
                    .filter(player -> player.getVisibility() != BACKGROUND)
                    .filter(miniGoomba::overlaps)
                    .findFirst()
                    .ifPresent(player -> meet(miniGoomba, player));
            }
            if (isGone(miniGoomba, screen)) {
                miniGoomba.setExpired(true);
                miniGoomba.detach();
                iterator.remove();
            }
        }
        tellPlayersHowManyCling(players);
    }

    /** Frozen and still drawn. */
    @Override
    public void updateWhileHalted() {
        // Nothing moves while gameplay is halted
    }

    @Override
    public void reset() {
        if (activeInstances.isEmpty()) {
            return;
        }
        final List<LevelScenePlayer> players = levelScenePlayers(activeInstances.getFirst().getGameEngine());
        activeInstances.forEach(MiniGoomba::detach);
        activeInstances.clear();
        tellPlayersHowManyCling(players);
    }

    /** @return how many mini-goombas cling to the player right now */
    public int countClingingTo(final LevelScenePlayer player) {
        return (int) activeInstances.stream()
            .filter(miniGoomba -> miniGoomba.isClinging() && miniGoomba.getHost() == player)
            .count();
    }

    private void meet(
        final MiniGoomba miniGoomba,
        final LevelScenePlayer player
    ) {
        if (miniGoomba.isPuffedBy(player)) {
            miniGoomba.puff();
            return;
        }
        final int clinging = countClingingTo(player);
        if (clinging < MAX_CLINGING) {
            miniGoomba.clingTo(player, clinging);
        }
    }

    private void shakeOffWhenTheHostCannotBeClungTo(final MiniGoomba miniGoomba) {
        if (!miniGoomba.isClinging()) {
            return;
        }
        final PlayerRuntimeState hostState = miniGoomba.getHost().getRuntimeState();
        if (hostState.isStarInvincible() || hostState.isDying()) {
            miniGoomba.shakeOff();
        }
    }

    private void tellPlayersHowManyCling(final List<LevelScenePlayer> players) {
        players.forEach(player -> player.getRuntimeState().setMiniGoombasClinging(countClingingTo(player)));
    }

    private boolean isGone(
        final MiniGoomba miniGoomba,
        final AxisAlignedBoundingBox screen
    ) {
        if (miniGoomba.isExpired()) {
            return true;
        }
        return !miniGoomba.isClinging()
            && (miniGoomba.hasFallenBelowTheLevel() || isPastTheDeletionEdge(miniGoomba, screen));
    }

    private List<LevelScenePlayer> levelScenePlayers(final GameEngine gameEngine) {
        return gameEngine.getAllPlayers().stream()
            .filter(LevelScenePlayer.class::isInstance)
            .map(LevelScenePlayer.class::cast)
            .toList();
    }
}
