package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.service.ColorVariantClaims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.swing.JOptionPane;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.ENEMY;
import static house.x1337.app.smb3.ui.editor.component.ColorVariantGuard.NONE_FREE_TITLE;
import static house.x1337.app.smb3.ui.editor.component.ColorVariantGuard.RESERVED_TITLE;
import static house.x1337.app.smb3.ui.editor.component.ColorVariantGuard.TAKEN_TITLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** The stamp forms save a color variant only from their drop-down, and only one no other stamp of its key holds. */
class ColorVariantGuardTest {
    private static final ColorVariantKey KEY = new ColorVariantKey(ENEMY, "GOOMBA_RED");
    private static final ColorVariant TWO = new ColorVariant(2);

    private final ColorVariantClaims claims = mock(ColorVariantClaims.class);
    private final ColorVariantGuard guard = new ColorVariantGuard(claims);

    @Test
    @DisplayName("A variant another stamp of the key holds is refused, naming that stamp")
    void aTakenVariantIsRefused() {
        // Prepare
        when(claims.findHolder(KEY, TWO, "mine")).thenReturn(Optional.of("Dark Red Goomba"));

        // Execute & Verify
        try (MockedStatic<JOptionPane> dialogs = mockStatic(JOptionPane.class)) {
            assertThat(guard.refusesTaken(null, KEY, TWO, "mine")).isTrue();
            dialogs.verify(() -> JOptionPane.showMessageDialog(any(), contains("Dark Red Goomba"), eq(TAKEN_TITLE),
                anyInt()));
        }
    }

    @Test
    @DisplayName("A free variant is saved without a word; none at all is refused")
    void freeAndNone() {
        // Prepare
        when(claims.findHolder(KEY, TWO, null)).thenReturn(Optional.empty());

        // Execute & Verify
        try (MockedStatic<JOptionPane> dialogs = mockStatic(JOptionPane.class)) {
            assertThat(guard.refusesTaken(null, KEY, TWO, null)).isFalse();
            assertThat(guard.refusesTaken(null, KEY, null, null)).as("Every variant taken").isTrue();
            dialogs.verify(() -> JOptionPane.showMessageDialog(any(), any(), eq(NONE_FREE_TITLE), anyInt()));
        }
    }

    @Test
    @DisplayName("Custom data that sets the color variant itself is refused")
    void theDataMayNotSetTheVariant() {
        // Execute & Verify
        try (MockedStatic<JOptionPane> dialogs = mockStatic(JOptionPane.class)) {
            assertThat(guard.refusesDataKey(null, Map.of("speed", "fast"))).isFalse();
            assertThat(guard.refusesDataKey(null, Map.of(ATTRIBUTE, "3"))).isTrue();
            dialogs.verify(() -> JOptionPane.showMessageDialog(any(), any(), eq(RESERVED_TITLE), anyInt()));
        }
    }

    @Test
    @DisplayName("A stamp may keep its own variant or take a free one, and its data holds the one picked")
    void ownAndFreeVariants() {
        // Prepare
        when(claims.findFree(KEY)).thenReturn(List.of(new ColorVariant(1), new ColorVariant(3)));

        // Execute & Verify
        assertThat(guard.variantsFor(KEY, TWO)).containsExactly(new ColorVariant(1), TWO, new ColorVariant(3));
        assertThat(guard.withVariant(Map.of("speed", "fast"), TWO))
            .containsOnly(entry("speed", "fast"), entry(ATTRIBUTE, 2));
    }
}
