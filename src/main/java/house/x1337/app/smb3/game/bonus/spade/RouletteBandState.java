package house.x1337.app.smb3.game.bonus.spade;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Where a band of the roulette is on its way from spinning to standing on a picture, in {@link #order}. */
@Getter
@RequiredArgsConstructor
public enum RouletteBandState {
    BOUNCING(5),
    DONE(6),
    LOCKING(4),
    SLOWING(3),
    SPINNING(1),
    WAITING(2);

    private final int order;

    public boolean isAtMost(final RouletteBandState other) {
        return order < other.order;
    }
}
