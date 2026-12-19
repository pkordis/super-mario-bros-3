package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.game.sound.SoundPlayer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.SoundEffect.SKID;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** The skid sound loops, once started, from the skid's first tick to its end. */
class WorldMapSkidSoundTest {
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final WorldMapSkidSound skidSound = new WorldMapSkidSound();

    @Test
    @DisplayName("The loop starts once on the skid's first tick and stops once when it ends")
    void theLoopSpansTheSkid() {
        // Execute
        skidSound.update(true, soundPlayer);
        skidSound.update(true, soundPlayer);
        skidSound.update(false, soundPlayer);
        skidSound.update(false, soundPlayer);

        // Verify
        verify(soundPlayer, times(1)).loop(SKID);
        verify(soundPlayer, times(1)).stopLoop(SKID);
    }

    @Test
    @DisplayName("Without a skid nothing plays")
    void nothingWithoutASkid() {
        // Execute
        skidSound.update(false, soundPlayer);

        // Verify
        verify(soundPlayer, never()).loop(SKID);
        verify(soundPlayer, never()).stopLoop(SKID);
    }
}