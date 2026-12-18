package house.x1337.app.smb3.game.level.toadhouse;

import lombok.Getter;

/**
 * The flight of an item out of a chest into its inventory slot, in screen pixels: launched upwards, pulled down by
 * {@value #GRAVITY} px per frame every frame, and moving sideways at the one speed that lands it on the slot. See
 * kb/toad-house.md, "The flight".
 */
@Getter
public final class InventoryItemFlight {
    static final double LAUNCH_Y_VELOCITY = -3.0;
    static final double GRAVITY = 2.0 / 16;

    private final double landingX;
    private final double landingY;
    private final double xVelocity;
    private double x;
    private double y;
    private double yVelocity = LAUNCH_Y_VELOCITY;
    private boolean landed;

    public InventoryItemFlight(
        final double startX,
        final double startY,
        final double landingX,
        final double landingY
    ) {
        this.x = startX;
        this.y = startY;
        this.landingX = landingX;
        this.landingY = landingY;
        this.xVelocity = (landingX - startX) / framesToLand(startY, landingY);
    }

    /** @return whether the item has landed on its slot */
    public boolean step() {
        if (landed) {
            return true;
        }
        x += xVelocity;
        y += yVelocity;
        yVelocity += GRAVITY;
        if (y >= landingY) {
            x = landingX;
            y = landingY;
            landed = true;
        }
        return landed;
    }

    private int framesToLand(
        final double startY,
        final double endY
    ) {
        double height = startY;
        double velocity = LAUNCH_Y_VELOCITY;
        int frames = 0;
        do {
            height += velocity;
            velocity += GRAVITY;
            frames++;
        } while (height < endY);
        return frames;
    }
}
