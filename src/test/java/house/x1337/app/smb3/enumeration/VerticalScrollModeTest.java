package house.x1337.app.smb3.enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static house.x1337.app.smb3.enumeration.VerticalScrollMode.BOTTOM_LOCKED;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.LOCKED;
import static org.assertj.core.api.Assertions.assertThat;

class VerticalScrollModeTest {
    @Test
    @DisplayName("The editor offers free first, then bottom-locked, then locked, by orders 0 to 2")
    void theEditorOrderIsFreeBottomLockedLocked() {
        // Execute & Verify
        assertThat(FREE.inEditorOrder()).containsExactly(FREE, BOTTOM_LOCKED, LOCKED);
        assertThat(Arrays.stream(VerticalScrollMode.values()).map(VerticalScrollMode::getOrder))
            .containsExactlyInAnyOrder(0, 1, 2);
    }
}
