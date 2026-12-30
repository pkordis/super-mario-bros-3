package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.annotation.Singleton;
import lombok.Getter;

/** Drives the free-falling wooden platforms of the running level. */
@Getter
@Singleton
public class WoodenPlatformMotionManager extends PlacedPlatformMotionManager<WoodenPlatform> {
    private final Class<WoodenPlatform> type = WoodenPlatform.class;
}
