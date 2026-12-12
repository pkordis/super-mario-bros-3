package house.x1337.app.smb3.enumeration.enemy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ThrowingBrotherMode implements EnemyMode {
    BLUE("blue"),
    GREEN("green");

    private final String framesFolder;
}
