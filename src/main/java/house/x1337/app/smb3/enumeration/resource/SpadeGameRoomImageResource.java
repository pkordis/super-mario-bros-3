package house.x1337.app.smb3.enumeration.resource;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The spade game's instruction room, one picture per player picture, Mario's colours or Luigi's. */
@Getter
@RequiredArgsConstructor
public enum SpadeGameRoomImageResource implements EnumeratedImageResourceType {
    BIG("classpath:/sprites/bonus/spade/room/room_big.png"),
    BIG_LUIGI("classpath:/sprites/bonus/spade/room/room_big_luigi.png"),
    RACCOON("classpath:/sprites/bonus/spade/room/room_raccoon.png"),
    RACCOON_LUIGI("classpath:/sprites/bonus/spade/room/room_raccoon_luigi.png"),
    SMALL("classpath:/sprites/bonus/spade/room/room_small.png"),
    SMALL_LUIGI("classpath:/sprites/bonus/spade/room/room_small_luigi.png");

    private final String path;
}
