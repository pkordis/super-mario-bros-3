package house.x1337.app.smb3.enumeration.enemy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** How Boom Boom fights between the first and the second stomp: in big jumps, or on wings. Both share the frames. */
@Getter
@RequiredArgsConstructor
public enum BoomBoomMode implements EnemyMode {
    BOUNCING("normal"),
    FLYING("normal");

    private final String framesFolder;
}