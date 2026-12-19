package house.x1337.app.smb3.enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static house.x1337.app.smb3.enumeration.ItemType.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_UP;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static org.assertj.core.api.Assertions.assertThat;

class ItemTypeTest {
    @Test
    @DisplayName("The Mushroom and the Flower make the player Super, the Leaf Raccoon, each with its sound")
    void thePowerUpsOfTheMapItems() {
        // Execute & Verify
        assertThat(SUPER_MUSHROOM.getPowerUp()).isEqualTo(NORMAL);
        assertThat(SUPER_MUSHROOM.getUseSound()).isEqualTo(POWER_UP);
        assertThat(FIRE_FLOWER.getPowerUp()).isEqualTo(FIRE);
        assertThat(FIRE_FLOWER.getUseSound()).isEqualTo(POWER_UP);
        assertThat(SUPER_LEAF.getPowerUp()).isEqualTo(RACCOON);
        assertThat(SUPER_LEAF.getUseSound()).isEqualTo(TANOOKI);
    }

    @Test
    @DisplayName("Only those three are power-ups, and every power-up has a sound")
    void onlyThreeItemsArePowerUps() {
        // Execute & Verify
        assertThat(Arrays.stream(ItemType.values()).filter(ItemType::isPowerUp))
            .containsExactlyInAnyOrder(FIRE_FLOWER, SUPER_LEAF, SUPER_MUSHROOM);
        assertThat(Arrays.stream(ItemType.values()).filter(item -> item.isPowerUp() != (item.getUseSound() != null)))
            .isEmpty();
    }
}
