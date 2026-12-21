package house.x1337.app.smb3.game.object.level.enemy.boomboom;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.Camera;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Image.Format;
import com.jme3.texture.Texture2D;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static org.assertj.core.api.Assertions.assertThat;

/** The backdrop and the air layer take four colours in turn, one a tick, then go back to what they were. */
class BackgroundColourRotationTest {
    @Test
    @DisplayName("Four colours a tick each, then the backdrop it found")
    void fourColoursThenBack() {
        // Prepare
        final ViewPort viewPort = new ViewPort("Main", new Camera(16, 16));
        viewPort.setBackgroundColor(ColorRGBA.Black);
        final BackgroundColourRotation rotation = new BackgroundColourRotation(viewPort, new Node("root"));
        final Set<ColorRGBA> seen = new HashSet<>();

        // Execute
        rotation.start(16);
        for (int tick = 0; tick < 15; tick++) {
            rotation.tick();
            seen.add(viewPort.getBackgroundColor().clone());
        }
        rotation.tick();

        // Verify
        assertThat(seen).hasSize(4).doesNotContain(ColorRGBA.Black);
        assertThat(viewPort.getBackgroundColor()).isEqualTo(ColorRGBA.Black);
        assertThat(rotation.getTicks()).isZero();
    }

    @Test
    @DisplayName("The air layer is filled with the colour, without its tiles, and gets its own picture back after")
    void theAirLayerIsFilled() {
        // Prepare
        final ViewPort viewPort = new ViewPort("Main", new Camera(16, 16));
        viewPort.setBackgroundColor(ColorRGBA.Black);
        final Node rootNode = new Node("root");
        final Material picture = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        picture.setTexture("ColorMap", new Texture2D(1, 1, Format.RGBA8));
        final Geometry air = new Geometry(AIR.getLayerName(), new Quad(1, 1));
        air.setMaterial(picture);
        rootNode.attachChild(air);
        final BackgroundColourRotation rotation = new BackgroundColourRotation(viewPort, rootNode);

        // Execute
        rotation.start(4);
        rotation.tick();

        // Verify
        assertThat(air.getMaterial()).isNotSameAs(picture);
        assertThat(air.getMaterial().getParam("ColorMap")).as("No tiles show").isNull();
        assertThat(air.getMaterial().getParam("Color").getValue()).isEqualTo(viewPort.getBackgroundColor());
        rotation.stop();
        assertThat(air.getMaterial()).isSameAs(picture);
        assertThat(viewPort.getBackgroundColor()).isEqualTo(ColorRGBA.Black);
    }
}
