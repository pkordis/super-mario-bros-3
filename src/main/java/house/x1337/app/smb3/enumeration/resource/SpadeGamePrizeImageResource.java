package house.x1337.app.smb3.enumeration.resource;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The digit of the spade game's "n UP", one per prize, by the lives it pays. */
@Getter
@RequiredArgsConstructor
public enum SpadeGamePrizeImageResource implements EnumeratedImageResourceType {
    FIVE(5, "classpath:/sprites/object/card/lives_bonus/digit_5.png"),
    THREE(3, "classpath:/sprites/object/card/lives_bonus/digit_3.png"),
    TWO(2, "classpath:/sprites/object/card/lives_bonus/digit_2.png");

    private final int lives;
    private final String path;
}
