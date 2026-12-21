package house.x1337.app.smb3.game.object.level.enemy.boomboom;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.Node;
import com.jme3.texture.Image.Format;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Eight stars fly out in a circle, moving on every tick at first and every 8th at the end, gone after 63 ticks. */
class BoomBoomExplosionTest {
    private final Node rootNode = new Node("root");

    @Test
    @DisplayName("The stars go out in eight directions, a quarter turn apart across and down")
    void theStarsFormACircle() {
        // Prepare
        final BoomBoomExplosion explosion = explosion();

        // Execute
        explosion.tick(0);

        // Verify
        assertThat(explosion.yOf(0) - 100).as("Straight up").isCloseTo(-2.0, within(1e-9));
        assertThat(explosion.xOf(0) - 50).isCloseTo(0.0, within(1e-9));
        assertThat(explosion.xOf(2) - 50).as("Straight right").isCloseTo(2.0, within(1e-9));
        assertThat(explosion.xSpeedOf(1)).isEqualTo(23);
        assertThat(rootNode.getQuantity()).isEqualTo(8);
    }

    @Test
    @DisplayName("They slow down as the timer runs out, and are gone after 63 ticks")
    void theStarsSlowDownAndGo() {
        // Prepare
        final BoomBoomExplosion explosion = explosion();
        int moves = 0;
        double lastY = explosion.yOf(0);

        // Execute
        for (int frame = 1; !explosion.isOver(); frame++) {
            explosion.tick(frame);
            if (explosion.yOf(0) != lastY) {
                moves++;
                lastY = explosion.yOf(0);
            }
        }

        // Verify
        assertThat(moves).as("16 + 8 + 4 + 2 moves, the last missing as the stars go").isBetween(28, 31);
        assertThat(rootNode.getQuantity()).isZero();
    }

    private BoomBoomExplosion explosion() {
        final Texture texture = new Texture2D(1, 1, Format.RGBA8);
        return new BoomBoomExplosion(
            new DesktopAssetManager(true),
            rootNode,
            new ScreenPixelGrid(),
            new Texture[] {texture, texture, texture, texture},
            30,
            0f,
            50,
            100
        );
    }
}