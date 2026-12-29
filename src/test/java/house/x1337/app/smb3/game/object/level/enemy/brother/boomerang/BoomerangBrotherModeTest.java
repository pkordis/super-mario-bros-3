package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.animator.BoomerangBrotherAnimator;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.enemy.asset.ThrowingBrotherAnimatorAssets;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static house.x1337.app.smb3.enumeration.enemy.ThrowingBrotherMode.BLUE;
import static house.x1337.app.smb3.enumeration.enemy.ThrowingBrotherMode.GREEN;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_ROW;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_COLUMN;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class BoomerangBrotherModeTest {
    private final Texture walk0 = mock(Texture.class);
    private final Texture walk1 = mock(Texture.class);
    private final Texture raised0 = mock(Texture.class);
    private final Texture raised1 = mock(Texture.class);

    private BoomerangBrotherTestWorld world;

    @BeforeEach
    void prepare() {
        world = new BoomerangBrotherTestWorld();
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("With no mode in his data he is green")
    void greenByDefault() {
        // Prepare
        final BoomerangBrother brother = new BoomerangBrother(world.getGameEngine(), of(BROTHER_COLUMN, BODY_ROW));

        // Execute
        brother.configure(new LevelObjectData(Map.of()));

        // Verify
        assertThat(brother.getMode()).isEqualTo(GREEN);
        assertThat(brother.getMode().getFramesFolder()).isEqualTo("green");
    }

    @Test
    @DisplayName("The blue mode only changes the frames folder")
    void blueIsALook() {
        // Execute
        final BoomerangBrother blue = world.brother(BLUE, 0);
        final BoomerangBrother green = world.brother(GREEN, 0);
        for (int tick = 0; tick < 120; tick++) {
            world.skipLevelTicks(1);
            blue.motionUpdate();
            green.motionUpdate();
        }

        // Verify
        assertThat(blue.getMode().getFramesFolder()).isEqualTo("blue");
        assertThat(blue.getPosition()).isEqualTo(green.getPosition());
    }

    @Test
    @DisplayName("Walking frames, raised-arm frames after a throw, and the first raised-arm frame once beaten")
    void theFrames() {
        // Prepare
        final BoomerangBrotherAnimator animator = new BoomerangBrotherAnimator();
        animator.getAssetsByLook().put(
            new EnemyLook(GREEN, ColorVariant.DEFAULT),
            new ThrowingBrotherAnimatorAssets(new Texture[]{walk0, walk1}, new Texture[]{raised0, raised1})
        );
        final BoomerangBrother brother = world.brother(GREEN, 0);

        // Execute & Verify
        assertThat(animator.frameTexture(brother)).isSameAs(walk0);
        brother.setWalkCounter(16);
        assertThat(animator.frameTexture(brother)).isSameAs(walk1);
        brother.setArmRaisedTicks(1);
        assertThat(animator.frameTexture(brother)).isSameAs(raised1);
        brother.setWalkCounter(0);
        assertThat(animator.frameTexture(brother)).isSameAs(raised0);
        brother.setWalkCounter(16);
        brother.onStruckByKickedObject(8);
        assertThat(animator.frameTexture(brother)).isSameAs(raised0);
    }
}
