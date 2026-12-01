package house.x1337.app.smb3.config.enumeration;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Hydrates the game enums once, before any test class is loaded, as {@link GameEnumProcessor} does when the
 * application starts. Most tests run without Spring.
 */
public class GameEnumLauncherSessionListener implements LauncherSessionListener {
    @Override
    public void launcherSessionOpened(final LauncherSession session) {
        new GameEnumHydrator().hydrateAll();
    }
}
