package house.x1337.app.smb3.model.game.enemy.asset;

import house.x1337.app.smb3.model.game.asset.loader.AnimatorAssetsLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import javax.imageio.ImageIO;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static org.assertj.core.api.Assertions.assertThat;

class BuzzyBeetleAnimatorAssetsTest {
    private static final String FRAMES_CONTEXT = "sprites/enemy/buzzybeetle/normal/";
    private static final String FORTRESS_FRAMES_CONTEXT = "sprites/fortress/enemy/buzzybeetle/normal/";

    @Test
    @DisplayName("The descriptor names the walk cycle, the shell, and the roll with the resting shell third")
    void descriptorNamesEveryFrame() {
        // Prepare
        final List<String> requestedFilenames = new ArrayList<>();

        // Execute
        final BuzzyBeetleAnimatorAssets assets = AnimatorAssetsLoader.load(
            BuzzyBeetleAnimatorAssets.class,
            FRAMES_CONTEXT,
            filename -> {
                requestedFilenames.add(filename);
                return null;
            }
        );

        // Verify
        assertThat(requestedFilenames).containsExactly(
            "buzzy_beetle_walk_1.png",
            "buzzy_beetle_walk_2.png",
            "buzzy_beetle_shell.png",
            "buzzy_beetle_shell_spin_1.png",
            "buzzy_beetle_shell_spin_2.png",
            "buzzy_beetle_shell.png",
            "buzzy_beetle_shell_spin_3.png"
        );
        assertThat(assets.walk()).hasSize(2);
        assertThat(assets.shellSpin()).hasSize(4);
    }

    @Test
    @DisplayName("Every frame is a single 16x16 tile, in the default and the fortress sprites")
    void everyFrameIsOneTile() throws IOException {
        for (final String context : List.of(FRAMES_CONTEXT, FORTRESS_FRAMES_CONTEXT)) {
            for (final String filename : filenames()) {
                // Execute
                final BufferedImage frame = readFrame(context + filename);

                // Verify
                assertThat(frame.getWidth())
                    .as("%s%s is one tile wide", context, filename)
                    .isEqualTo(TILE_SPRITE_SIZE);
                assertThat(frame.getHeight())
                    .as("%s%s is one tile tall", context, filename)
                    .isEqualTo(TILE_SPRITE_SIZE);
            }
        }
    }

    private List<String> filenames() {
        final LinkedHashSet<String> filenames = new LinkedHashSet<>();
        AnimatorAssetsLoader.load(
            BuzzyBeetleAnimatorAssets.class,
            FRAMES_CONTEXT,
            filename -> {
                filenames.add(filename);
                return null;
            }
        );
        return List.copyOf(filenames);
    }

    private BufferedImage readFrame(final String path) throws IOException {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(path)) {
            assertThat(input).as("%s exists on the classpath", path).isNotNull();
            return ImageIO.read(input);
        }
    }
}
