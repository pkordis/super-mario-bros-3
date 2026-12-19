package house.x1337.app.smb3.game.bonus.spade;

import com.jme3.asset.AssetManager;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.resource.SpadeGamePrizeImageResource;
import house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.Arrays;
import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.enumeration.PlayerIdentityType.LUIGI;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.PlayerMode.TANOOKI;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.BIG;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.BIG_LUIGI;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.RACCOON_LUIGI;
import static house.x1337.app.smb3.enumeration.resource.SpadeGameRoomImageResource.SMALL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** The room's picture by power-up and player, and the pictures the screen is given. */
class SpadeGameScreenTest {
    private final SpadeGameScreen screen = new SpadeGameScreen(
        mock(AssetManager.class),
        mock(ScreenPixelGrid.class),
        NORMAL,
        MARIO,
        new SpadeGameRoom(),
        new SpadeGameRoulette(mock(RandomGenerator.class))
    );

    @Test
    @DisplayName("Small and raccoon have their own room, every other power-up the big one, Luigi in his own colours")
    void theRoomPictureByPowerUp() {
        // Execute & Verify
        assertThat(screen.roomPictureOf(SHRUNK, MARIO)).isEqualTo(SMALL);
        assertThat(screen.roomPictureOf(RACCOON, LUIGI)).isEqualTo(RACCOON_LUIGI);
        for (final PlayerMode mode : new PlayerMode[] {FIRE, NORMAL, TANOOKI}) {
            assertThat(screen.roomPictureOf(mode, MARIO)).as(mode.name()).isEqualTo(BIG);
            assertThat(screen.roomPictureOf(mode, LUIGI)).as(mode.name()).isEqualTo(BIG_LUIGI);
        }
    }

    @Test
    @DisplayName("Every room and prize picture is on the classpath, and each prize has its digit")
    void thePicturesExist() {
        // Prepare
        final DefaultResourceLoader loader = new DefaultResourceLoader();

        // Execute & Verify
        Arrays.stream(SpadeGameRoomImageResource.values())
            .forEach(picture -> assertThat(loader.getResource(picture.getPath()).exists()).as(picture.name()).isTrue());
        Arrays.stream(SpadeGamePrizeImageResource.values())
            .forEach(picture -> assertThat(loader.getResource(picture.getPath()).exists()).as(picture.name()).isTrue());
        assertThat(Arrays.stream(SpadeGamePrizeImageResource.values()).map(SpadeGamePrizeImageResource::getLives))
            .containsExactlyInAnyOrder(2, 3, 5);
    }
}
