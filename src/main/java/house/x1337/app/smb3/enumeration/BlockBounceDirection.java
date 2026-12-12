package house.x1337.app.smb3.enumeration;

/**
 * Which way a bouncing block moves out of its cell before it comes back.
 */
public enum BlockBounceDirection {
    DOWN,
    LEFT,
    RIGHT,
    UP;

    public BlockBounceDirection opposite() {
        return switch (this) {
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
            case UP -> DOWN;
        };
    }
}
