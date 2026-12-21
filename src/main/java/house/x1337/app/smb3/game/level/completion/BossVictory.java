package house.x1337.app.smb3.game.level.completion;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.LevelMusic;
import house.x1337.app.smb3.model.event.BossVictoryEvent;
import house.x1337.app.smb3.model.event.LevelCompletedEvent;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import lombok.Getter;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.SoundEffect.CASINO_BEEP;

/**
 * The end of a level whose boss is beaten, from the player taking what the boss left: the victory jingle, the player
 * held where they stand, the time turned into score once the jingle is over, a pause of {@value #PAUSE_TICKS} ticks
 * and the level completed. See kb/boom-boom.md, "The ball".
 */
@Getter
public final class BossVictory {
    static final int PAUSE_TICKS = 64;

    private final GameEngine gameEngine;
    private final LevelScenePlayer player;
    private int pauseTicks;
    private boolean completed;

    public BossVictory(final GameEngine gameEngine, final LevelScenePlayer player) {
        this.gameEngine = gameEngine;
        this.player = player;
        player.standStill();
        player.getPosition().setDX(0);
        gameEngine.publish(new BossVictoryEvent());
    }

    public void tick() {
        if (completed) {
            return;
        }
        if (pauseTicks > 0) {
            pauseTicks--;
            if (pauseTicks == 0) {
                complete();
            }
            return;
        }
        if (getBean(LevelMusic.class).isJinglePlaying()) {
            return;
        }
        if (TimeBonus.convertStep(player.getPlayerData())) {
            gameEngine.getSoundPlayer().play(CASINO_BEEP);
            return;
        }
        pauseTicks = PAUSE_TICKS;
    }

    private void complete() {
        completed = true;
        final PlayerIdentity identity = player.getPlayerData().getIdentity();
        gameEngine.publish(new LevelCompletedEvent(identity == null ? null : identity.getType()));
    }
}
