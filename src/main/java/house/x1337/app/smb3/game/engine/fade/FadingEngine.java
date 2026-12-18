package house.x1337.app.smb3.game.engine.fade;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.Spatial.CullHint;
import house.x1337.app.smb3.annotation.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.game.engine.fade.FadeDirection.IN;
import static house.x1337.app.smb3.game.engine.fade.FadeDirection.OUT;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.BRIGHTNESS_ROWS;

/**
 * The screen fades and the closing border, and what a level scene shows while it fades in: only its background, the
 * spatials carrying {@link #BACKGROUND} as user data, set to {@code true}. See kb/screen-fades.md.
 */
@Slf4j
@Singleton
public final class FadingEngine {
    public static final String BACKGROUND = "LevelSceneBackground";

    private final Map<Spatial, CullHint> hiddenSprites = new IdentityHashMap<>();
    private ClosingBorder closingBorder;
    private FadeDirection direction;
    private FadeProfile profile;
    private Runnable onComplete;
    private boolean blocking;
    private boolean heldBlack;
    private boolean running;
    private int elapsedTicks;

    /**
     * Starts fading to black, replacing any fade under way.
     *
     * @param profile    the fade's timing
     * @param onComplete run once on the engine thread, inside {@link #tick()}, when the screen is black; may be
     *                   {@code null}
     */
    public void fadeOut(final FadeProfile profile, final Runnable onComplete) {
        start(OUT, profile, onComplete);
    }

    /**
     * Starts fading in from (nearly) black, replacing any fade under way.
     *
     * @param profile    the fade's timing
     * @param onComplete run once on the engine thread, inside {@link #tick()}, when the colours are back; may be
     *                   {@code null}
     */
    public void fadeIn(final FadeProfile profile, final Runnable onComplete) {
        start(IN, profile, onComplete);
    }

    /**
     * Closes a black border in over the game area, replacing any fade under way, then holds the whole screen black as
     * a fade-out does. It halts gameplay while it runs.
     *
     * @param onComplete run once on the engine thread, inside {@link #tick()}, on the tick after the border has
     *                   closed; may be {@code null}
     */
    public void closeTheBorder(final Runnable onComplete) {
        this.profile = null;
        this.direction = OUT;
        this.closingBorder = new ClosingBorder();
        this.onComplete = onComplete;
        this.elapsedTicks = 0;
        this.running = true;
        this.heldBlack = false;
        this.blocking = true;
        log.debug("Closing border started");
    }

    /**
     * Advances the fade by one simulation tick and, on the tick it completes, runs its callback. The state is settled
     * before the callback runs, so the callback may start the next fade.
     */
    public void tick() {
        if (!running) {
            return;
        }
        elapsedTicks++;
        if (!isComplete()) {
            return;
        }
        running = false;
        heldBlack = direction == OUT;
        closingBorder = null;
        final Runnable callback = onComplete;
        onComplete = null;
        log.debug("Fade {} complete after {} tick(s)", direction, elapsedTicks);
        if (callback != null) {
            callback.run();
        }
    }

    /**
     * @return how dark the screen is, from 0 (full colour) to 1 (black), in quarters; 0 while a border closes
     */
    public float getDarkness() {
        if (heldBlack) {
            return 1f;
        }
        if (!running || closingBorder != null) {
            return 0f;
        }
        final int stepsDone = Math.min(profile.getSteps(), elapsedTicks / profile.getFramesPerStep());
        final int rowsDown = direction == OUT
            ? Math.min(BRIGHTNESS_ROWS, stepsDone)
            : Math.max(0, BRIGHTNESS_ROWS - 1 - stepsDone);
        return rowsDown / (float) BRIGHTNESS_ROWS;
    }

    public Optional<ClosingBorder> getClosingBorder() {
        return Optional.ofNullable(closingBorder);
    }

    /**
     * @return {@code true} while a fade is under way
     */
    public boolean isFading() {
        return running;
    }

    /** @return whether a blocking fade-in runs, the screen coming back from black over a halted game */
    public boolean isFadingIn() {
        return blocking && running && direction == IN;
    }

    /**
     * One rendered frame of a level scene's sprites: while the scene fades in, every child of {@code scene} that is not
     * background is hidden; once the fade is over, each gets back the cull hint it had.
     *
     * @param levelScene whether {@code scene} is a level scene; the world map's sprites are left alone
     */
    public void updateSprites(
        final Node scene,
        final boolean levelScene
    ) {
        if (levelScene && isFadingIn()) {
            for (final Spatial child : scene.getChildren()) {
                if (!Boolean.TRUE.equals(child.getUserData(BACKGROUND))) {
                    hiddenSprites.putIfAbsent(child, child.getLocalCullHint());
                    child.setCullHint(CullHint.Always);
                }
            }
            return;
        }
        hiddenSprites.forEach(Spatial::setCullHint);
        hiddenSprites.clear();
    }
    /**
     * @return {@code true} while a blocking fade or a closing border runs, or while the screen is held black after
     *         one
     */
    public boolean isHaltingGameplay() {
        return blocking && (running || heldBlack);
    }

    /**
     * Drops any fade and shows full colour. Called when an engine starts, since this singleton outlives each engine.
     */
    public void reset() {
        profile = null;
        direction = null;
        closingBorder = null;
        onComplete = null;
        elapsedTicks = 0;
        running = false;
        heldBlack = false;
        blocking = false;
        hiddenSprites.clear();
    }

    private boolean isComplete() {
        if (closingBorder != null) {
            if (closingBorder.isClosed()) {
                return true;
            }
            closingBorder.advance();
            return false;
        }
        final int completionTick = direction == OUT ? profile.totalFrames() + 1 : profile.totalFrames();
        return elapsedTicks >= completionTick;
    }

    private void start(
        final FadeDirection direction,
        final FadeProfile profile,
        final Runnable onComplete
    ) {
        this.profile = profile;
        this.direction = direction;
        this.closingBorder = null;
        this.onComplete = onComplete;
        this.elapsedTicks = 0;
        this.running = true;
        this.heldBlack = false;
        this.blocking = profile.isBlocking();
        log.debug(
            "Fade {} started: {} step(s) of {} tick(s)",
            direction,
            profile.getSteps(),
            profile.getFramesPerStep()
        );
    }
}
