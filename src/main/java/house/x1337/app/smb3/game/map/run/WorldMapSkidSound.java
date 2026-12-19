package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.game.sound.SoundPlayer;

import static house.x1337.app.smb3.enumeration.SoundEffect.SKID;

/**
 * The skid sound of the skid back after a death: looped, with no gap between its bursts, from the skid's first tick
 * to its last. See kb/world-map-runtime.md, "The skid back after a death".
 */
public final class WorldMapSkidSound {
    private boolean looping;

    public void update(
        final boolean skidding,
        final SoundPlayer soundPlayer
    ) {
        if (skidding && !looping) {
            soundPlayer.loop(SKID);
            looping = true;
        } else if (!skidding && looping) {
            soundPlayer.stopLoop(SKID);
            looping = false;
        }
    }
}