package house.x1337.app.smb3.enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.InventoryItemLook.FULL;
import static house.x1337.app.smb3.enumeration.InventoryItemLook.SILHOUETTE;
import static house.x1337.app.smb3.enumeration.ItemType.POWER_WING;
import static house.x1337.app.smb3.enumeration.ItemType.STARMAN;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.ItemType.WARP_WHISTLE;
import static org.assertj.core.api.Assertions.assertThat;

/** A picture of black, white, a body colour and a transparent pixel, with a little noise in the black and white. */
class InventoryItemLookTest {
    private static final int BLACK = 0xFF000000;
    private static final int NOISY_BLACK = 0xFF040404;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int NOISY_WHITE = 0xFFFBFBFB;
    private static final int RED = 0xFFF83800;
    private static final int TRANSPARENT = 0;

    private final int[] picture = {BLACK, NOISY_BLACK, WHITE, NOISY_WHITE, RED, TRANSPARENT};

    @Test
    @DisplayName("A filled silhouette keeps the outline and the body black, and makes the white transparent")
    void aFilledSilhouetteKeepsTheBody() {
        // Execute
        final int[] mushroom = SILHOUETTE.render(picture, SUPER_MUSHROOM);
        final int[] wing = SILHOUETTE.render(picture, POWER_WING);

        // Verify
        assertThat(mushroom).containsExactly(BLACK, BLACK, TRANSPARENT, TRANSPARENT, BLACK, TRANSPARENT);
        assertThat(wing).isEqualTo(mushroom);
    }

    @Test
    @DisplayName("Any other item's silhouette keeps only the outline black")
    void anOutlineSilhouetteKeepsOnlyTheOutline() {
        // Execute & Verify
        for (final ItemType item : new ItemType[] {STARMAN, SUPER_LEAF, WARP_WHISTLE}) {
            assertThat(SILHOUETTE.render(picture, item))
                .as(item.name())
                .containsExactly(BLACK, BLACK, TRANSPARENT, TRANSPARENT, TRANSPARENT, TRANSPARENT);
        }
        assertThat(picture).as("The picture is left as it is")
            .containsExactly(BLACK, NOISY_BLACK, WHITE, NOISY_WHITE, RED, TRANSPARENT);
    }

    @Test
    @DisplayName("The full look is a copy of the picture")
    void theFullLookIsACopy() {
        // Execute
        final int[] full = FULL.render(picture, SUPER_MUSHROOM);

        // Verify
        assertThat(full).isEqualTo(picture).isNotSameAs(picture);
    }
}
