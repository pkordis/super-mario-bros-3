package house.x1337.app.smb3.model.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.ENEMY;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.LEVEL_OBJECT;
import static org.assertj.core.api.Assertions.assertThat;

/** A color variant key tells records apart by kind, type and data, the data compared in its text form. */
class ColorVariantKeyTest {
    @Test
    @DisplayName("Records of one type with other data have other keys")
    void otherDataIsAnotherKey() {
        // Execute & Verify
        assertThat(new ColorVariantKey(LEVEL_OBJECT, "QUESTION_BLOCK", Map.of("reward", "COIN")))
            .isNotEqualTo(new ColorVariantKey(LEVEL_OBJECT, "QUESTION_BLOCK", Map.of("reward", "SUPER_LEAF")))
            .isNotEqualTo(new ColorVariantKey(LEVEL_OBJECT, "QUESTION_BLOCK"));
    }

    @Test
    @DisplayName("Data that differs only in form, order or spacing is the same key")
    void dataInTextFormIsTheSameKey() {
        // Prepare
        final Map<String, Object> stored = new HashMap<>();
        stored.put("numberOfCoins", 10);
        stored.put("invisible", true);

        // Execute & Verify
        assertThat(new ColorVariantKey(LEVEL_OBJECT, "BRICK_BLOCK_WITH_REWARD", stored)).isEqualTo(new ColorVariantKey(
            LEVEL_OBJECT,
            "BRICK_BLOCK_WITH_REWARD",
            Map.of("invisible", "true", " numberOfCoins", "10 ")
        ));
    }

    @Test
    @DisplayName("A key without data equals one with no data")
    void noDataIsEmptyData() {
        // Execute & Verify
        assertThat(new ColorVariantKey(ENEMY, "GOOMBA_RED", null)).isEqualTo(new ColorVariantKey(ENEMY, "GOOMBA_RED"));
    }
}
