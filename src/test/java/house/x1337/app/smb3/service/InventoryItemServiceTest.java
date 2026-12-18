package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.model.repository.InventoryItemRecord;
import house.x1337.app.smb3.repository.InventoryItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import static house.x1337.app.smb3.enumeration.InventoryItemLook.FULL;
import static house.x1337.app.smb3.enumeration.InventoryItemLook.SILHOUETTE;
import static house.x1337.app.smb3.enumeration.ItemType.*;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryItemServiceTest {
    private final InventoryItemRepository repository = mock(InventoryItemRepository.class);
    private final InventoryItemService service = new InventoryItemService(repository);

    @Test
    @DisplayName("A 16 x 16 picture onboards a world map item and is stored under its name")
    void aPictureOnboardsTheItem() {
        // Prepare
        final BufferedImage picture = new BufferedImage(16, 16, TYPE_INT_ARGB);
        picture.setRGB(3, 4, 0xFFFF0000);

        // Execute
        service.save(SUPER_MUSHROOM, picture);

        // Verify
        assertThat(service.isOnboarded(SUPER_MUSHROOM)).isTrue();
        assertThat(service.getOnboarded()).containsExactly(SUPER_MUSHROOM);
        assertThat(service.findPicture(SUPER_MUSHROOM)).hasValueSatisfying(argb ->
            assertThat(argb[4 * 16 + 3]).isEqualTo(0xFFFF0000));
        verify(repository).upsert(any(InventoryItemRecord.class));
    }

    @Test
    @DisplayName("Every picture is kept as its silhouette too, the Super Mushroom's filled, and the caller gets a copy")
    void thePictureIsKeptAsItsSilhouette() {
        // Prepare
        final BufferedImage picture = new BufferedImage(16, 16, TYPE_INT_ARGB);
        picture.setRGB(3, 4, 0xFFFF0000);
        picture.setRGB(5, 4, 0xFF000000);
        picture.setRGB(6, 4, 0xFFFFFFFF);
        service.save(SUPER_MUSHROOM, picture);

        // Execute
        final int[] silhouette = service.findPicture(SUPER_MUSHROOM, SILHOUETTE).orElseThrow();
        silhouette[4 * 16 + 5] = 0;

        // Verify
        assertThat(service.findPicture(SUPER_MUSHROOM, SILHOUETTE)).hasValueSatisfying(argb -> {
            assertThat(argb[4 * 16 + 3]).as("The body").isEqualTo(0xFF000000);
            assertThat(argb[4 * 16 + 5]).as("The outline").isEqualTo(0xFF000000);
            assertThat(argb[4 * 16 + 6]).as("The white").isZero();
        });
        assertThat(service.findPicture(SUPER_MUSHROOM, FULL)).hasValueSatisfying(argb ->
            assertThat(argb[4 * 16 + 3]).isEqualTo(0xFFFF0000));
        assertThat(service.findPicture(FIRE_FLOWER, SILHOUETTE)).isEmpty();
    }

    @Test
    @DisplayName("Any picture that is not exactly 16 x 16 is refused, and nothing is stored")
    void otherSizesAreRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> service.save(SUPER_MUSHROOM, new BufferedImage(16, 6, TYPE_INT_ARGB)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("exactly 16 x 16");
        assertThatThrownBy(() -> service.save(SUPER_MUSHROOM, new BufferedImage(32, 32, TYPE_INT_ARGB)))
            .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).upsert(any());
        assertThat(service.isOnboarded(SUPER_MUSHROOM)).isFalse();
    }

    @Test
    @DisplayName("Only the items the world map uses can be onboarded, so far only the random ones")
    void onlyWorldMapItemsCanBeOnboarded() {
        // Execute & Verify
        assertThat(service.getOnboardable()).containsExactly(FIRE_FLOWER, SUPER_LEAF, SUPER_MUSHROOM);
        assertThatThrownBy(() -> service.save(STARMAN, new BufferedImage(16, 16, TYPE_INT_ARGB)))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("The cache starts from the stored pictures, leaving out names that are no longer items")
    void theCacheStartsFromTheStoredPictures() {
        // Prepare
        when(repository.findAll()).thenReturn(List.of(
            InventoryItemRecord.builder().id("SUPER_MUSHROOM").argbData(new int[256]).build(),
            InventoryItemRecord.builder().id("GOLDEN_MUSHROOM").argbData(new int[256]).build()
        ));

        // Execute
        service.initCache();

        // Verify
        assertThat(service.getOnboarded()).containsExactly(SUPER_MUSHROOM);
    }
}
