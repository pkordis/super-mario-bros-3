package house.x1337.app.smb3.game.object.level.enemy.animator;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.enemy.GoombaMode;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.Goomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.animator.GoombaAnimator;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.enemy.asset.GoombaAnimatorAssets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.enemy.GoombaMode.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.GoombaMode.RED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** One animator per enemy type loads each mode and color variant it meets from its own folder, once. */
class EnemyAnimatorColorVariantTest {
    private final DesktopAssetManager assetManager = new DesktopAssetManager(true);
    private final GoombaAnimator animator = new GoombaAnimator();

    @Test
    @DisplayName("A variant 1 Goomba is drawn from the 1/ folder of its mode, a variant 0 one from the folder itself")
    void eachVariantHasItsFolder() {
        // Execute
        final GoombaAnimatorAssets plain = animator.assetsFor(goomba(NORMAL, ColorVariant.DEFAULT));
        final GoombaAnimatorAssets variant1 = animator.assetsFor(goomba(NORMAL, new ColorVariant(1)));
        final GoombaAnimatorAssets redVariant1 = animator.assetsFor(goomba(RED, new ColorVariant(1)));

        // Verify
        assertThat(nameOf(plain.walk()[0])).isEqualTo("sprites/enemy/goomba/normal/0/goomba_left.png");
        assertThat(nameOf(variant1.walk()[0])).isEqualTo("sprites/enemy/goomba/normal/1/goomba_left.png");
        assertThat(nameOf(redVariant1.walk()[0])).isEqualTo("sprites/enemy/goomba/red/1/goomba_left.png");
        assertThat(animator.getAssetsByLook()).hasSize(3);
    }

    @Test
    @DisplayName("Each mode and variant is loaded once, on first use, and dropped on reset")
    void loadedOnce() {
        // Prepare
        final Goomba first = goomba(NORMAL, new ColorVariant(1));
        final Goomba second = goomba(NORMAL, new ColorVariant(1));

        // Execute
        final GoombaAnimatorAssets loaded = animator.assetsFor(first);
        final GoombaAnimatorAssets again = animator.assetsFor(second);
        animator.reset();

        // Verify
        assertThat(again).isSameAs(loaded);
        assertThat(animator.getAssetsByLook()).isEmpty();
    }

    @Test
    @DisplayName("A variant with no sprites fails, naming the enemy and its mode, the variant and what is missing")
    void aMissingVariantFails() {
        // Execute & Verify
        assertThatThrownBy(() -> animator.assetsFor(goomba(NORMAL, new ColorVariant(9))))
            .isInstanceOfSatisfying(MissingColorVariantSpritesException.class, missing -> {
                assertThat(missing.getObjectType()).endsWith("(" + NORMAL.getFramesFolder() + ")");
                assertThat(missing.getVariant()).isEqualTo(new ColorVariant(9));
            })
            .hasMessageContaining("sprites/enemy/goomba/normal/9/");
    }

    private Goomba goomba(final GoombaMode mode, final ColorVariant variant) {
        final Goomba goomba = mock(Goomba.class);
        when(goomba.getMode()).thenReturn(mode);
        when(goomba.getColorVariant()).thenReturn(variant);
        when(goomba.getAssetManager()).thenReturn(assetManager);
        return goomba;
    }

    private String nameOf(final Texture texture) {
        return texture.getKey().getName();
    }
}
