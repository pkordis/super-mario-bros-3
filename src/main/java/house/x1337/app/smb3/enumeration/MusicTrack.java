package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.game.sound.SoundTrack;
import lombok.Getter;

/**
 * Every music track the game can play: the songs, which loop, and the short jingles, which play once. Each
 * constant holds the classpath asset path of its {@code .ogg} file, the label the editor shows for it, whether it
 * loops, whether it has a faster version, and the {@link GameContext} it belongs to: the world map's songs
 * ({@code WORLD_*}) and the warp zone to {@link GameContext#WORLD_MAP}, everything else to
 * {@link GameContext#LEVEL_SCENE}.
 *
 * <p>A track's faster version, played once the level is hurried, is the file of the same name under
 * {@value #FASTER_DIRECTORY}. See {@code kb/sound.md}, "Faster music after Hurry Up".
 *
 * <p>Level scenes store the constant's name, so renaming or removing a constant breaks the scenes that use it.
 *
 * @see house.x1337.app.smb3.game.sound.SoundPlayer#play(MusicTrack)
 */
@Getter
@GameEnum
public enum MusicTrack implements SoundTrack {
    AIRSHIP,
    ATHLETIC,
    BATTLE_LOST,
    BOWSER,
    COIN_HEAVEN,
    COURSE_CLEAR,
    CURSED_KINGS,
    ENDING,
    FORTRESS,
    GAME_OVER,
    HAMMER_BROS,
    HURRY_UP,
    KING_RESTORED,
    KOOPA_KIDS,
    MUSIC_BOX,
    N_SPADE,
    OVERWORLD,
    PLAYER_DOWN,
    P_SWITCH,
    STAR,
    TOAD_HOUSE,
    UNDERGROUND,
    VICTORY_FANFARE,
    WARP_ZONE,
    WATERWORLD,
    WORLD_1_GRASS_LAND,
    WORLD_2_DESERT_LAND,
    WORLD_3_WATER_LAND,
    WORLD_4_GIANT_LAND,
    WORLD_5_SKY_LAND,
    WORLD_6_ICE_LAND,
    WORLD_7_PIPE_LAND,
    WORLD_8_DARK_LAND;

    private static final String FASTER_DIRECTORY = "sound/music/faster/";

    private String path;
    private String label;
    private boolean looping;
    private boolean faster;
    private GameContext context;

    public String getFasterPath() {
        return FASTER_DIRECTORY + path.substring(path.lastIndexOf('/') + 1);
    }
}
