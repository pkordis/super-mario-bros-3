package house.x1337.app.smb3.game.engine.fade;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static org.assertj.core.api.Assertions.assertThat;

/** While a level scene fades in only its background shows. */
class FadingEngineSpritesTest {
    private final FadingEngine fadingEngine = new FadingEngine();
    private final Node scene = new Node("Root");
    private final Node layer = new Node("Layer");
    private final Node player = new Node("Player");
    private final Node hiddenEnemy = new Node("Enemy");

    @BeforeEach
    void prepare() {
        layer.setUserData(FadingEngine.BACKGROUND, true);
        hiddenEnemy.setCullHint(CullHint.Always);
        scene.attachChild(layer);
        scene.attachChild(player);
        scene.attachChild(hiddenEnemy);
    }

    @Test
    @DisplayName("While a level scene fades in only its background shows, and every sprite gets its own look back after")
    void onlyTheBackgroundShowsWhileTheSceneFadesIn() {
        // Prepare
        fadingEngine.fadeIn(STANDARD, null);

        // Execute
        fadingEngine.updateSprites(scene, true);
        player.setCullHint(CullHint.Inherit);
        fadingEngine.updateSprites(scene, true);
        final CullHint playerDuringTheFade = player.getLocalCullHint();
        for (int tick = 0; tick < STANDARD.totalFrames(); tick++) {
            fadingEngine.tick();
        }
        fadingEngine.updateSprites(scene, true);

        // Verify
        assertThat(playerDuringTheFade).as("Hidden again, whatever set it meanwhile").isEqualTo(CullHint.Always);
        assertThat(player.getLocalCullHint()).isEqualTo(CullHint.Inherit);
        assertThat(hiddenEnemy.getLocalCullHint()).as("Back as it was").isEqualTo(CullHint.Always);
        assertThat(layer.getLocalCullHint()).isEqualTo(CullHint.Inherit);
    }

    @Test
    @DisplayName("A sprite that arrives during the fade-in is hidden too, from the next frame")
    void aSpriteArrivingDuringTheFadeInIsHidden() {
        // Prepare
        fadingEngine.fadeIn(STANDARD, null);
        fadingEngine.updateSprites(scene, true);
        final Node coin = new Node("Coin");
        scene.attachChild(coin);

        // Execute
        fadingEngine.updateSprites(scene, true);

        // Verify
        assertThat(coin.getLocalCullHint()).isEqualTo(CullHint.Always);
    }

    @Test
    @DisplayName("The world map's sprites and a fade-out hide nothing")
    void onlyALevelSceneFadingInHidesItsSprites() {
        // Prepare
        fadingEngine.fadeIn(STANDARD, null);
        fadingEngine.updateSprites(scene, false);
        final CullHint onTheMap = player.getLocalCullHint();
        fadingEngine.fadeOut(STANDARD, null);

        // Execute
        fadingEngine.updateSprites(scene, true);

        // Verify
        assertThat(onTheMap).isEqualTo(CullHint.Inherit);
        assertThat(player.getLocalCullHint()).isEqualTo(CullHint.Inherit);
    }
}