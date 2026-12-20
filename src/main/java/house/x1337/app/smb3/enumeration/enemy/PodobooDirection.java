package house.x1337.app.smb3.enumeration.enemy;

/**
 * How a Podoboo travels, set by its {@value #DIRECTION_ATTRIBUTE} data: up out of the lava and back, or down from the
 * ceiling and back.
 */
public enum PodobooDirection {
    HIGH_TO_LOW,
    LOW_TO_HIGH;

    public static final String DIRECTION_ATTRIBUTE = "direction";
}
