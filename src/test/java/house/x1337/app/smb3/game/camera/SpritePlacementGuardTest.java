package house.x1337.app.smb3.game.camera;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every moving sprite is placed through {@link ScreenPixelGrid}, so it stays on the camera's screen-pixel grid. A
 * translation set anywhere else is either a fixed offset listed in {@link #FIXED_OFFSETS}, with the number of calls
 * the file holds, or a new sprite that must go through the grid.
 */
class SpritePlacementGuardTest {
    private static final Path SOURCES = Path.of("src", "main", "java");
    private static final Pattern TRANSLATION_SETTER = Pattern.compile("\\.setLocalTranslation\\(");
    private static final Map<String, Integer> FIXED_OFFSETS = Map.ofEntries(
        // The spade game's pictures, in whole pixels inside the screen node
        entry("house/x1337/app/smb3/game/bonus/spade/SpadeGameScreen.java", 1),
        // The grid itself
        entry("house/x1337/app/smb3/game/camera/ScreenPixelGrid.java", 1),
        // The tile layers and their moving parts at the origin, and the camera target's start, which is not drawn
        entry("house/x1337/app/smb3/game/engine/GameEngineRenderer.java", 3),
        // The spade game's camera target, which is not drawn and never moves
        entry("house/x1337/app/smb3/game/engine/bonus/SpadeGameContext.java", 1),
        // The fade's bands, laid out in the screen's own space
        entry("house/x1337/app/smb3/game/engine/fade/FadeOverlayState.java", 1),
        // An inventory award in flight, in whole pixels of the window's own space
        entry("house/x1337/app/smb3/game/hud/InventoryItemFlightOverlayState.java", 1),
        // The map's layers, its NPC node and the picture of a lock being opened, at the origin
        entry("house/x1337/app/smb3/game/map/run/WorldMapScene.java", 3),
        // The frame and the intro's pieces, in whole pixels inside the screen node
        entry("house/x1337/app/smb3/game/map/run/WorldMapScreen.java", 2),
        // The quads, in whole pixels inside the player node
        entry("house/x1337/app/smb3/game/player/level/animator/LevelScenePlayerAnimator.java", 2),
        // The TIME-UP message, in whole pixels of the game area's own space
        entry("house/x1337/app/smb3/game/player/level/death/TimeUpOverlayState.java", 1),
        // The badge, half a tile inside the player node, and the puff, centred on the player's cell
        entry("house/x1337/app/smb3/game/player/map/WorldMapPlayer.java", 2)
    );

    @Test
    @DisplayName("Only the screen-pixel grid and the listed fixed offsets set a translation")
    void onlyTheGridPlacesMovingSprites() throws IOException {
        // Prepare
        final Map<String, Integer> expected = new TreeMap<>(FIXED_OFFSETS);

        // Execute
        final Map<String, Integer> found = translationSettersPerFile();

        // Verify
        assertThat(found)
            .as("Place moving sprites with ScreenPixelGrid.place; list a fixed offset here only if it never moves")
            .isEqualTo(expected);
    }

    private Map<String, Integer> translationSettersPerFile() throws IOException {
        final Map<String, Integer> found = new TreeMap<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (final Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                final int count = countOf(Files.readString(file));
                if (count > 0) {
                    found.put(SOURCES.relativize(file).toString().replace('\\', '/'), count);
                }
            }
        }
        return found;
    }

    private int countOf(final String source) {
        final Matcher matcher = TRANSLATION_SETTER.matcher(source);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }
}
