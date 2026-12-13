package house.x1337.app.smb3.game.map.run;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/** The stages of {@link WorldMapReturn}. {@link #getOrder()} gives the order they run in. */
@Getter
@RequiredArgsConstructor
public enum WorldMapReturnStage {
    BONUSES(3),
    CLEAR_EFFECT(1),
    LAST_WAIT(6),
    LOCKS(2),
    MARCH(5),
    OVER(7),
    WAIT_BEFORE_THE_CLEAR_EFFECT(0),
    WAIT_BEFORE_THE_MARCH(4);

    private final int order;

    public WorldMapReturnStage next() {
        return Arrays.stream(values())
            .filter(stage -> stage.order == order + 1)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(this + " is the last stage"));
    }
}
