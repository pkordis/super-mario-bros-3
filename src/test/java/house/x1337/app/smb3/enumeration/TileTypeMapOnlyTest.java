package house.x1337.app.smb3.enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class TileTypeMapOnlyTest {

    @ParameterizedTest
    @EnumSource(TileType.class)
    @DisplayName("Every level scene tile type is available outside world maps")
    void levelSceneTypesAreNotMapOnly(final TileType type) {
        // Execute & Verify
        assertThat(type.isMapOnly()).as("%s is a level scene type", type).isFalse();
    }
}
