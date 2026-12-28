package house.x1337.app.smb3.game.object.level.water;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.WaterProbe.OPEN;
import static house.x1337.app.smb3.enumeration.WaterProbe.SOLID;
import static house.x1337.app.smb3.enumeration.WaterProbe.WATER;
import static org.assertj.core.api.Assertions.assertThat;

/** Whether an object is in water, and when going in or out splashes. */
class WaterContactTest {
    @Test
    @DisplayName("Going into water and out of it again splashes each time")
    void inAndOut() {
        // Prepare
        final WaterContact contact = new WaterContact();

        // Execute & Verify
        assertThat(contact.update(OPEN)).isFalse();
        assertThat(contact.update(WATER)).isTrue();
        assertThat(contact.isInWater()).isTrue();
        assertThat(contact.update(WATER)).isFalse();
        assertThat(contact.update(OPEN)).isTrue();
        assertThat(contact.isInWater()).isFalse();
    }

    @Test
    @DisplayName("Solid ground changes nothing, and coming out of it into water makes no splash")
    void solidGround() {
        // Prepare
        final WaterContact contact = new WaterContact();
        contact.update(WATER);

        // Execute & Verify
        assertThat(contact.update(SOLID)).isFalse();
        assertThat(contact.isInWater()).as("Still in water").isTrue();
        assertThat(contact.update(OPEN)).as("Straight out of the ground").isFalse();
        assertThat(contact.isInWater()).isFalse();
    }
}
