package house.x1337.app.smb3.game.sound;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.game.engine.LevelRunStart;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.event.BossBattleStartedEvent;
import house.x1337.app.smb3.model.event.BossVictoryEvent;
import house.x1337.app.smb3.model.event.LevelCardCollectedEvent;
import house.x1337.app.smb3.model.event.PlayerDeathStartedEvent;
import house.x1337.app.smb3.model.event.PlayerTimerHurryUpEvent;
import house.x1337.app.smb3.model.event.PowerSwitchActivatedEvent;
import house.x1337.app.smb3.model.event.PowerSwitchExpiredEvent;
import house.x1337.app.smb3.model.event.SoundPlayCompleteEvent;
import house.x1337.app.smb3.model.event.StarInvincibilityMusicEndedEvent;
import house.x1337.app.smb3.model.event.StarInvincibilityStartedEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.MusicTrack.COURSE_CLEAR;
import static house.x1337.app.smb3.enumeration.MusicTrack.HURRY_UP;
import static house.x1337.app.smb3.enumeration.MusicTrack.KOOPA_KIDS;
import static house.x1337.app.smb3.enumeration.MusicTrack.PLAYER_DOWN;
import static house.x1337.app.smb3.enumeration.MusicTrack.VICTORY_FANFARE;
import static house.x1337.app.smb3.enumeration.MusicTrack.P_SWITCH;
import static house.x1337.app.smb3.enumeration.MusicTrack.STAR;

/**
 * Decides what music plays during a level, so no gameplay class has to.
 *
 * <p>The music the level wants is {@link MusicTrack#P_SWITCH} while the P-switch window is open, otherwise
 * {@link MusicTrack#STAR} while the star's music runs, otherwise the scene's background music, otherwise silence. A
 * star collected while one is running starts its music over. Every level build starts it from the beginning through
 * {@link #start(LevelScene, LevelRunStart)}, except that a run carried over from another scene keeps a track that
 * is already playing when the new scene wants the same one.
 *
 * <p>Three moments play a jingle, which stops the music and plays once:
 * <ul>
 *     <li>the timer stepping down to 100 plays {@link MusicTrack#HURRY_UP}; after it the music the level wants
 *         starts again from its beginning, in its faster version,</li>
 *     <li>a death plays {@link MusicTrack#PLAYER_DOWN},</li>
 *     <li>the end-level card plays {@link MusicTrack#COURSE_CLEAR}, or {@link MusicTrack#VICTORY_FANFARE} when it
 *         makes three matching cards, and the ball a beaten boss leaves plays {@link MusicTrack#VICTORY_FANFARE}.</li>
 * </ul>
 * After all but the first the level stays silent until it is built again. While a jingle plays, the P-switch opening or
 * closing only changes what plays once the jingle is over. A boss waking up ({@link BossBattleStartedEvent}) makes
 * {@link MusicTrack#KOOPA_KIDS} the level's music and closes the P-switch's music.
 *
 * <p>Once the hurry-up jingle has ended the level is hurried: every track it wants plays in its faster version where
 * there is one ({@link MusicTrack#isFaster()}), the P-switch music and the next scene's music included, until a death,
 * the card or a fresh build. A carried-over build that cuts the hurry-up jingle hurries the level too. See
 * {@code kb/sound.md}, "Faster music after Hurry Up".
 *
 * <p>Everything here follows events: a jingle's end is its {@link SoundPlayCompleteEvent}, and the P-switch is
 * {@link PowerSwitchActivatedEvent} and {@link PowerSwitchExpiredEvent}. A window closed by a fresh level build, by a
 * death or by the card publishes nothing: the build calls {@link #start(LevelScene, LevelRunStart)}, which reads the
 * window, and the death's and the card's jingles silence the level anyway. A build carried over from another scene
 * finds the window still open, so the P-switch music plays on through the scene change.
 *
 * <p>It is a singleton that outlives each engine, so it subscribes through {@link #subscribe()} once per engine, as
 * an engine's {@code destroy()} purges the bus.
 */
@Singleton
@RequiredArgsConstructor
public final class LevelMusic {
    private final GameEventBus gameEventBus;
    private final SoundPlayer soundPlayer;
    private final PowerSwitchTimeWindow powerSwitchTimeWindow;

    private MusicTrack sceneTrack;
    private boolean powerSwitchOpen;
    private boolean starMusicOn;
    private MusicTrack jingle;
    private boolean silenced;
    @Getter
    private boolean hurried;

    /** Listens for the jingles' moments and ends, and for the P-switch. Called once by each engine as it starts. */
    public void subscribe() {
        reset();
        hurried = false;
        gameEventBus.subscribe(PlayerTimerHurryUpEvent.class, event -> playJingle(HURRY_UP));
        gameEventBus.subscribe(PlayerDeathStartedEvent.class, event -> playJingle(PLAYER_DOWN));
        gameEventBus.subscribe(LevelCardCollectedEvent.class, event -> playJingle(
            event.isThreeOfAKind() ? VICTORY_FANFARE : COURSE_CLEAR
        ));
        gameEventBus.subscribe(SoundPlayCompleteEvent.class, this::onSoundPlayComplete);
        gameEventBus.subscribe(PowerSwitchActivatedEvent.class, event -> onPowerSwitchChanged(true));
        gameEventBus.subscribe(PowerSwitchExpiredEvent.class, event -> onPowerSwitchChanged(false));
        gameEventBus.subscribe(StarInvincibilityStartedEvent.class, event -> onStarMusicChanged(true));
        gameEventBus.subscribe(StarInvincibilityMusicEndedEvent.class, event -> onStarMusicChanged(false));
        gameEventBus.subscribe(BossBattleStartedEvent.class, event -> startTheBossMusic());
        gameEventBus.subscribe(BossVictoryEvent.class, event -> playJingle(VICTORY_FANFARE));
    }

    /**
     * Starts the music of a freshly built level, cutting any jingle still playing.
     *
     * @param levelScene the scene just built, whose background music may be {@code null}
     * @param start      how the run started: a carried-over run keeps the track already playing if it is the
     *                   scene's own
     */
    public void start(final LevelScene levelScene, final LevelRunStart start) {
        hurried = start.isCarryOver() && (hurried || jingle == HURRY_UP);
        reset();
        sceneTrack = levelScene.getBackgroundMusic();
        powerSwitchOpen = powerSwitchTimeWindow.isActive();
        final MusicTrack wanted = wantedTrack();
        if (start.isCarryOver() && wanted != null && wanted == soundPlayer.getCurrentTrack()) {
            return;
        }
        playWanted();
    }

    /** @return whether a jingle is still playing */
    public boolean isJinglePlaying() {
        return jingle != null;
    }

    private void reset() {
        jingle = null;
        silenced = false;
        powerSwitchOpen = false;
        starMusicOn = false;
    }

    private void playJingle(final MusicTrack track) {
        soundPlayer.play(track);
        jingle = track;
        silenced = track != HURRY_UP;
        hurried = hurried && !silenced;
    }

    private void onSoundPlayComplete(final SoundPlayCompleteEvent event) {
        if (event.getTrack() != jingle) {
            return;
        }
        if (jingle == HURRY_UP) {
            hurried = true;
        }
        jingle = null;
        if (!silenced) {
            playWanted();
        }
    }

    private void onPowerSwitchChanged(final boolean open) {
        if (open == powerSwitchOpen) {
            return;
        }
        powerSwitchOpen = open;
        if (jingle == null && !silenced) {
            playWanted();
        }
    }

    /** The boss's fight cancels the P-switch and plays the boss music from then on, the star's music aside. */
    private void startTheBossMusic() {
        sceneTrack = KOOPA_KIDS;
        powerSwitchOpen = false;
        if (jingle == null && !silenced) {
            playWanted();
        }
    }

    private void onStarMusicChanged(final boolean on) {
        if (!on && !starMusicOn) {
            return;
        }
        starMusicOn = on;
        if (jingle == null && !silenced) {
            playWanted();
        }
    }

    private void playWanted() {
        final MusicTrack wanted = wantedTrack();
        if (wanted == null) {
            soundPlayer.stopMusic();
        } else {
            soundPlayer.play(wanted, hurried);
        }
    }

    private MusicTrack wantedTrack() {
        if (powerSwitchOpen) {
            return P_SWITCH;
        }
        return starMusicOn ? STAR : sceneTrack;
    }
}
