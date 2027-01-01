package house.x1337.app.smb3.enumeration.enemy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum HammerBrotherMode implements EnemyMode {
    NORMAL("normal");

    private final String framesFolder;
}
