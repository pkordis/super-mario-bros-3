package house.x1337.app.smb3.model.game.player.level.asset;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.object.level.projectile.PlayerFireballAnimator;
import house.x1337.app.smb3.model.game.asset.loader.AnimatorAssetsLoader;
import house.x1337.app.smb3.model.game.projectile.asset.PlayerFireballAnimatorAssets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** The fire suit's and the player fireball's frames are all listed and all on the classpath. */
class FireAnimatorAssetsTest {
    private static final String FIRE_SUIT = "sprites/player/mario/level/fire/";

    @Test
    @DisplayName("Every fire suit frame, the throw poses included, is there")
    void theFireSuitFrames() {
        // Prepare
        final List<String> loaded = new ArrayList<>();

        // Execute
        final FireAnimatorAssets assets = AnimatorAssetsLoader.load(
            FireAnimatorAssets.class,
            FIRE_SUIT,
            filename -> record(loaded, FIRE_SUIT + filename)
        );

        // Verify
        assertThat(assets.throwOnGround()).hasSize(3);
        assertThat(assets.throwInAir()).hasSize(3);
        assertThat(loaded).allSatisfy(path -> assertThat(getClass().getClassLoader().getResource(path))
            .as(path)
            .isNotNull());
    }

    @Test
    @DisplayName("The fireball has two patterns and its poof four frames")
    void theFireballFrames() {
        // Prepare
        final List<String> loaded = new ArrayList<>();
        final String context = PlayerFireballAnimator.FRAMES_CONTEXT;

        // Execute
        final PlayerFireballAnimatorAssets assets = AnimatorAssetsLoader.load(
            PlayerFireballAnimatorAssets.class,
            context,
            filename -> record(loaded, context + filename)
        );

        // Verify
        assertThat(assets.frames()).hasSize(2);
        assertThat(assets.poof()).hasSize(4);
        assertThat(loaded).allSatisfy(path -> assertThat(getClass().getClassLoader().getResource(path))
            .as(path)
            .isNotNull());
    }

    private Texture record(final List<String> loaded, final String path) {
        loaded.add(path);
        return mock(Texture.class);
    }
}
