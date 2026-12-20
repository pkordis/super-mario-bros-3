package house.x1337.app.smb3.game.player.level.death;

import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.model.event.LevelSceneResetRequestedEvent;
import house.x1337.app.smb3.model.event.PlayerDeathFallEndedEvent;
import house.x1337.app.smb3.model.event.PlayerDeathStartedEvent;
import house.x1337.app.smb3.model.event.PlayerDiedEvent;
import house.x1337.app.smb3.model.event.SoundPlayCompleteEvent;
import house.x1337.app.smb3.model.event.TimeUpEndedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static house.x1337.app.smb3.enumeration.MusicTrack.COURSE_CLEAR;
import static house.x1337.app.smb3.enumeration.MusicTrack.PLAYER_DOWN;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.FELL_OFF;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.LAVA;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.THROE;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.TIME_UP;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * How a death ends: {@code PlayerDeathStartedEvent}, then the end of the death music ({@code SoundPlayCompleteEvent}
 * for {@code PLAYER_DOWN}) and, for a death by an enemy, the body's fall off the level ({@code
 * PlayerDeathFallEndedEvent}), then a single {@code PlayerDiedEvent}.
 */
class PlayerDeathEventChainTest {
    private GameEventBus bus;
    private PlayerDeathSequence sequence;
    private AtomicInteger playerDied;

    @BeforeEach
    void prepare() {
        bus = new GameEventBus();
        sequence = new PlayerDeathSequence(bus);
        playerDied = new AtomicInteger();
        subscribeTheEngine();
    }

    @Test
    @DisplayName("A pit death ends with the death music, exactly once")
    void aPitDeathEndsWithTheMusic() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(FELL_OFF));

        // Execute
        final int beforeTheMusicEnds = playerDied.get();
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));

        // Verify
        assertThat(beforeTheMusicEnds).as("Not while the music plays").isZero();
        assertThat(playerDied.get()).as("Once, with the music").isEqualTo(1);
        assertThat(sequence.isDeathInProgress()).isFalse();
    }

    @Test
    @DisplayName("A death by an enemy waits for the music after the body has fallen off the level")
    void aThroeWaitsForTheMusic() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(THROE));

        // Execute
        bus.publish(new PlayerDeathFallEndedEvent());
        final int whileTheMusicPlays = playerDied.get();
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));

        // Verify
        assertThat(whileTheMusicPlays).as("The body is gone, the music plays on").isZero();
        assertThat(playerDied.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("A death by an enemy waits for the body when the music ends first")
    void aThroeWaitsForTheBody() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(THROE));

        // Execute
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));
        final int whileTheBodyFalls = playerDied.get();
        bus.publish(new PlayerDeathFallEndedEvent());

        // Verify
        assertThat(whileTheBodyFalls).as("The music is over, the body still falls").isZero();
        assertThat(playerDied.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("A death in the lava ends like a death by an enemy: the body's fall and the music, with no message")
    void aLavaDeathEndsLikeAThroe() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(LAVA));

        // Execute
        bus.publish(new PlayerDeathFallEndedEvent());
        final int whileTheMusicPlays = playerDied.get();
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));

        // Verify
        assertThat(whileTheMusicPlays).isZero();
        assertThat(playerDied.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("A time-up death ends with its message, not with the music and the body")
    void aTimeUpDeathEndsWithItsMessage() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(TIME_UP));

        // Execute
        bus.publish(new PlayerDeathFallEndedEvent());
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));
        final int beforeTheMessageEnds = playerDied.get();
        bus.publish(new TimeUpEndedEvent());
        bus.publish(new TimeUpEndedEvent());

        // Verify
        assertThat(beforeTheMessageEnds).as("The body is gone and the music over").isZero();
        assertThat(playerDied.get()).as("Once, with the message").isEqualTo(1);
    }

    @Test
    @DisplayName("Another death is not ended by a time-up message")
    void anotherDeathIgnoresTheMessage() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(THROE));

        // Execute
        bus.publish(new TimeUpEndedEvent());

        // Verify
        assertThat(playerDied.get()).isZero();
        assertThat(sequence.isDeathInProgress()).isTrue();
    }

    @Test
    @DisplayName("Another track's end does not end a death")
    void anotherTracksEndIsIgnored() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(FELL_OFF));

        // Execute
        bus.publish(new SoundPlayCompleteEvent(COURSE_CLEAR));

        // Verify
        assertThat(playerDied.get()).isZero();
        assertThat(sequence.isDeathInProgress()).isTrue();
    }

    @Test
    @DisplayName("Without a death, the music's end and a fallen body change nothing")
    void nothingWithoutADeath() {
        // Execute
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));
        bus.publish(new PlayerDeathFallEndedEvent());

        // Verify
        assertThat(playerDied.get()).isZero();
    }

    @Test
    @DisplayName("The R reset makes the sequence forget the death, so a late music end changes nothing")
    void theResetForgetsTheDeathInProgress() {
        // Prepare
        bus.publish(new PlayerDeathStartedEvent(FELL_OFF));

        // Execute
        bus.publish(LevelSceneResetRequestedEvent.builder().build());
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));

        // Verify
        assertThat(sequence.isDeathInProgress()).isFalse();
        assertThat(playerDied.get()).isZero();
    }

    @Test
    @DisplayName("After an engine is destroyed, the next one subscribes again and a death still ends once")
    void itWorksInASecondSession() {
        // Prepare - a first session that ends mid-death, its listeners purged with its engine
        bus.publish(new PlayerDeathStartedEvent(FELL_OFF));
        bus.purgeEventListeners();

        // Execute - the second engine's start-up, then a pit death in it
        subscribeTheEngine();
        final boolean inProgressAtTheStart = sequence.isDeathInProgress();
        bus.publish(new PlayerDeathStartedEvent(FELL_OFF));
        bus.publish(new SoundPlayCompleteEvent(PLAYER_DOWN));

        // Verify
        assertThat(inProgressAtTheStart).as("The first session's death is forgotten").isFalse();
        assertThat(playerDied.get()).as("The level ends once").isEqualTo(1);
    }

    /** What {@code GameEngine.simpleInitApp} does, plus a listener that counts the level's ends. */
    private void subscribeTheEngine() {
        sequence.subscribe();
        bus.subscribe(PlayerDiedEvent.class, event -> playerDied.incrementAndGet());
    }
}
