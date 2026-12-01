package house.x1337.app.smb3.ui.editor.map.menu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorldMapSizeRulesTest {
    private final WorldMapSizeRules rules = new WorldMapSizeRules();

    @Test
    @DisplayName("A map is 64 x 9 to 256 x 256 tiles")
    void theBounds() {
        // Execute & Verify
        assertThat(rules.validate(64, 9)).isEmpty();
        assertThat(rules.validate(256, 256)).isEmpty();
        assertThat(rules.validate(63, 9)).hasValueSatisfying(reason -> assertThat(reason).contains("at least"));
        assertThat(rules.validate(64, 8)).isPresent();
        assertThat(rules.validate(257, 9)).hasValueSatisfying(reason -> assertThat(reason).contains("at most"));
        assertThat(rules.validate(64, 257)).isPresent();
        assertThat(rules.describe()).isEqualTo("64 to 256 columns, 9 to 256 rows.");
    }
}
