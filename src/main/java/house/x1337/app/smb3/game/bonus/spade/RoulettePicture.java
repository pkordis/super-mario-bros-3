package house.x1337.app.smb3.game.bonus.spade;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** A picture the roulette's bands can line up, and the lives it pays when all three show it. */
@Getter
@RequiredArgsConstructor
public enum RoulettePicture {
    FLOWER(3),
    MUSHROOM(2),
    STAR(5);

    private final int lives;
}
