package house.x1337.app.smb3.model.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

/** A stamp type has color variants 0 to 15, each with its own sprite folder named by the path's placeholder. */
class ColorVariantTest {
    @Test
    @DisplayName("A variant's path has the variant's number where the placeholder is, file names and patterns kept")
    void theVariantFolder() {
        // Prepare
        final ColorVariant three = new ColorVariant(3);

        // Execute & Verify
        assertThat(ColorVariant.DEFAULT.pathOf("sprites/enemy/goomba/normal/{variant}/goomba_left.png"))
            .isEqualTo("sprites/enemy/goomba/normal/0/goomba_left.png");
        assertThat(three.pathOf("sprites/enemy/goomba/normal/{variant}/goomba_left.png"))
            .isEqualTo("sprites/enemy/goomba/normal/3/goomba_left.png");
        assertThat(three.pathOf("classpath:/sprites/object/block/question/{variant}/frame_{0,3}.png"))
            .isEqualTo("classpath:/sprites/object/block/question/3/frame_{0,3}.png");
        assertThat(three.pathOf("sprites/projectile/boomerang/{variant}/"))
            .isEqualTo("sprites/projectile/boomerang/3/");
    }

    @Test
    @DisplayName("A path with no placeholder names no variant folder and is refused")
    void aPathWithoutThePlaceholder() {
        // Execute & Verify
        assertThatThrownBy(() -> ColorVariant.DEFAULT.pathOf("sprites/enemy/goomba/normal/goomba_left.png"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("{variant}");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 16})
    @DisplayName("A variant outside 0 to 15 does not exist")
    void outOfRange(final int number) {
        // Execute & Verify
        assertThatThrownBy(() -> new ColorVariant(number)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("There are sixteen variants, 0 first, and a variant is written into a stamp's data")
    void allAndWrite() {
        // Prepare
        final Map<String, Object> data = new HashMap<>(Map.of("reward", "COIN"));

        // Execute
        new ColorVariant(15).writeTo(data);

        // Verify
        assertThat(ColorVariant.DEFAULT.all())
            .hasSize(16)
            .startsWith(ColorVariant.DEFAULT)
            .endsWith(new ColorVariant(15));
        assertThat(data).containsOnly(entry("reward", "COIN"), entry(ATTRIBUTE, 15));
    }
}
