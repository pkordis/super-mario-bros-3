package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.sound.SoundTrack;
import lombok.Getter;

/**
 * Every sound effect the game can play. Each constant holds the classpath asset path of its {@code .ogg} file, the
 * label the editor shows for it, the {@link GameContext} it belongs to, and the {@link SoundChannel} it plays on with
 * the {@link SoundChannelRule} it claims that channel by. The world map's sounds (moving across it, entering a level,
 * a level cleared, a cleared panel or the inventory flipping over, the map's Hammer Bros. and airship moving, the
 * twirl) belong to {@link GameContext#WORLD_MAP},
 * everything else to {@link GameContext#LEVEL_SCENE}. {@link #POWER_ON} is one seamless cycle of the full P-meter's
 * sound, made to be looped.
 *
 * <p>Most effects cut whatever sounds on their channel, themselves included. The 1-up and the airship lock theirs
 * until they end, and the tail wag waits for a silent channel. The time-bonus beep, asked for on every tick, is
 * therefore restarted on every tick and heard as one continuous tone. The skid and the boomerang, also asked for on
 * every tick, play through instead, so each is heard back to back for as long as it is asked for. The skid is the same
 * recording as the {@link #TWIRL}.
 *
 * @see house.x1337.app.smb3.game.sound.SoundPlayer#play(SoundEffect)
 * @see house.x1337.app.smb3.game.sound.SoundPlayer#loop(SoundEffect)
 */
@Getter
@GameEnum
public enum SoundEffect implements SoundTrack {
    AIRSHIP_MOVEMENT,
    BLOCK,
    BOOMERANG,
    BOWSER_FIREBALL,
    BREAKING_BLOCK,
    CANNONBALL,
    CASINO_BEEP,
    COIN,
    ENEMY_STOMP,
    FIREBALL,
    FONT_BEEP,
    HAMMER_BRO_MOVEMENT,
    INVENTORY_FLIP,
    JUMP,
    KOOPA_SHELL,
    LEVEL_CLEAR,
    LEVEL_START,
    MOVE_CURSOR,
    N_SPADE_CLEAR,
    ONE_UP,
    PAUSE,
    PLAYER_SPIN,
    POWER_DOWN,
    POWER_ON,
    POWER_UP,
    POWER_UP_BLOCK,
    SKID,
    SUPER_JUMP,
    TAIL_WAG,
    TANOOKI,
    TWIRL,
    VINE,
    WORLD_START,
    WRONG;

    private String path;
    private String label;
    private GameContext context;
    private SoundChannel channel;
    private SoundChannelRule channelRule;
}
