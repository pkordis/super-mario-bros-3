package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.annotation.Singleton;
import lombok.Getter;

/** Drives the cable-bound wooden platforms of the running level. */
@Getter
@Singleton
public class CableBoundWoodenPlatformMotionManager extends PlacedPlatformMotionManager<CableBoundWoodenPlatform> {
    private final Class<CableBoundWoodenPlatform> type = CableBoundWoodenPlatform.class;
}
