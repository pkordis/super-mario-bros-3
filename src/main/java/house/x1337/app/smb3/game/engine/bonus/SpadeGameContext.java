package house.x1337.app.smb3.game.engine.bonus;

import com.jme3.scene.Node;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.bonus.spade.SpadeGameRoom;
import house.x1337.app.smb3.game.bonus.spade.SpadeGameRoulette;
import house.x1337.app.smb3.game.bonus.spade.SpadeGameScreen;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.model.event.SpadeGameEndedEvent;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Random;

import static house.x1337.app.smb3.GameConstants.GAME_TILES_Y;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.MusicTrack.N_SPADE;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_ON;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;

/**
 * The spade game, shown by the engine in place of a level or a map: the instruction room, a fade to the roulette, and
 * the roulette until it is won or lost, when {@link SpadeGameEndedEvent} is published for the way back to the map.
 * Both stop keys play it; no player is spawned. See kb/spade-game.md.
 */
@Getter
@RequiredArgsConstructor
public final class SpadeGameContext implements GameEngineAware {
    private PlayerInputHandler input;
    private SpadeGameScreen screen;
    private boolean ended;
    private boolean leavingTheRoom;
    private boolean ringing;
    private boolean showingTheRoulette;
    private final Node cameraTarget = new Node("CameraTarget");
    private final SpadeGameRoom room = new SpadeGameRoom();
    private final GameEngine gameEngine;
    private final PlayerMode mode;
    private final SpadeGameRoulette roulette;

    public SpadeGameContext(
        final GameEngine gameEngine,
        final PlayerMode mode
    ) {
        this(gameEngine, mode, new SpadeGameRoulette(new Random()));
    }

    /** Puts the room on the screen, holds the camera on it and starts the bonus game music. */
    public void build() {
        input = getBean(PlayerInputHandler.class, gameEngine);
        cameraTarget.setLocalTranslation(VIEWPORT_TILES_X / 2f, GAME_TILES_Y / 2f, 0);
        gameEngine.getRootNode().attachChild(cameraTarget);
        gameEngine.getCameraState().setTarget(cameraTarget);
        gameEngine.getCameraState().setLevelSceneBounds(VIEWPORT_TILES_X, GAME_TILES_Y);
        final PlayerIdentity identity = gameEngine.getPlayerData().getIdentity();
        screen = getBean(
            SpadeGameScreen.class,
            gameEngine.getAssetManager(),
            gameEngine.getScreenPixelGrid(),
            mode,
            identity == null ? MARIO : identity.getType(),
            room,
            roulette
        );
        gameEngine.getRootNode().attachChild(screen.getNode());
        soundPlayer().play(N_SPADE);
    }

    /** One tick of the game. A press made while a fade runs is used up, as the game does not run then. */
    public void tick() {
        final boolean pressed = input.consumePress(HANDLER_JUMP) | input.consumePress(HANDLER_RUN);
        if (ended || fadingEngine().isHaltingGameplay()) {
            return;
        }
        if (!showingTheRoulette) {
            tickTheRoom(pressed);
            return;
        }
        roulette.tick(pressed, gameEngine.getPlayerData()).forEach(soundPlayer()::play);
        ring(roulette.isRinging());
        if (roulette.isOver()) {
            ended = true;
            gameEngine.publish(new SpadeGameEndedEvent());
        }
    }

    public void update() {
        screen.follow(gameEngine.getCameraState().getPosition());
    }

    public void tearDown() {
        ring(false);
        if (input != null) {
            input.detachInput();
        }
        if (screen != null) {
            screen.getNode().removeFromParent();
        }
        cameraTarget.removeFromParent();
    }

    private void tickTheRoom(final boolean pressed) {
        if (leavingTheRoom) {
            return;
        }
        room.tick(pressed).ifPresent(soundPlayer()::play);
        if (room.isOver()) {
            leavingTheRoom = true;
            fadingEngine().fadeOut(STANDARD, this::showTheRoulette);
        }
    }

    private void showTheRoulette() {
        showingTheRoulette = true;
        screen.showTheRoulette();
        fadingEngine().fadeIn(STANDARD, null);
    }

    private void ring(final boolean now) {
        if (now == ringing) {
            return;
        }
        ringing = now;
        if (now) {
            soundPlayer().loop(POWER_ON);
        } else {
            soundPlayer().stopLoop(POWER_ON);
        }
    }

    private FadingEngine fadingEngine() {
        return gameEngine.getFadingEngine();
    }

    private SoundPlayer soundPlayer() {
        return gameEngine.getSoundPlayer();
    }
}
