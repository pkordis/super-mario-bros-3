package house.x1337.app.smb3.game.hud;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.model.ImageResource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.CELL_HEIGHT;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.CELL_WIDTH;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.HUD_HEIGHT;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.HUD_WIDTH;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.BOTTOM_Y;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.TIMER_DIGITS;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.TIMER_X;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

/** A stopped timer is left off the status bar in a level, and shown as 000 where it is always shown, as on the map. */
class HeadsUpDisplayTimerRenderingTest {
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private ImageResource baseImage;
    private int[] basePixels;

    @BeforeEach
    void prepare() throws IOException {
        // ImageResource and PlayerIdentity are prototype beans built through getBean; a plain instance stands in.
        staticBeanFactory = mockStatic(
            StaticBeanFactory.class,
            invocation -> invocation.<Class<?>>getArgument(0).getDeclaredConstructor().newInstance()
        );
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("hud/hud_base.png")) {
            final BufferedImage image = ImageIO.read(input);
            basePixels = image.getRGB(0, 0, HUD_WIDTH, HUD_HEIGHT, null, 0, HUD_WIDTH);
        }
        baseImage = ImageResource.fromData(basePixels.clone(), HUD_WIDTH, HUD_HEIGHT);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A cleared timer is not drawn in a level")
    void aClearedTimerIsHiddenInALevel() {
        // Prepare
        final TestRenderer renderer = new TestRenderer(baseImage, false);
        renderer.initFontRenderer();

        // Execute
        final int[] pixels = renderer.renderToPixels(player());

        // Verify
        assertThat(timer(pixels)).isEqualTo(timer(basePixels));
    }

    @Test
    @DisplayName("Where the timer is always shown, a cleared timer reads 000")
    void aClearedTimerReadsZeroOnTheMap() {
        // Prepare
        final TestRenderer renderer = new TestRenderer(baseImage, true);
        renderer.initFontRenderer();
        final int[] zero = renderer.pixels(renderer.digitGlyph(0));

        // Execute
        final int[] pixels = renderer.renderToPixels(player());

        // Verify
        for (int digit = 0; digit < TIMER_DIGITS; digit++) {
            final int[] cell = cell(pixels, TIMER_X + digit * CELL_WIDTH);
            for (int index = 0; index < cell.length; index++) {
                if (zero[index] >>> 24 > 0) {
                    assertThat(cell[index]).as("Digit %d, pixel %d", digit, index).isEqualTo(zero[index]);
                }
            }
        }
        assertThat(timer(pixels)).isNotEqualTo(timer(basePixels));
    }

    @Test
    @DisplayName("A running time under 100 keeps its leading zero: 90 reads 090")
    void aShortTimeIsZeroPadded() {
        // Prepare
        final TestRenderer renderer = new TestRenderer(baseImage, false);
        renderer.initFontRenderer();
        final PlayerData playerData = player();
        playerData.getPlayerTimer().setInitialTime(90);
        playerData.getPlayerTimer().start();

        // Execute
        final int[] pixels = renderer.renderToPixels(playerData);

        // Verify
        assertDigit(pixels, renderer, 0, 0);
        assertDigit(pixels, renderer, 1, 9);
        assertDigit(pixels, renderer, 2, 0);
    }

    @Test
    @DisplayName("A timer that ran out still reads 000 in a level")
    void anExpiredTimerReadsZero() {
        // Prepare
        final TestRenderer renderer = new TestRenderer(baseImage, false);
        renderer.initFontRenderer();
        final PlayerData playerData = player();
        playerData.getPlayerTimer().setInitialTime(1);
        playerData.getPlayerTimer().start();
        while (playerData.getTimer() > 0) {
            playerData.getPlayerTimer().tick();
        }

        // Execute
        final int[] pixels = renderer.renderToPixels(playerData);

        // Verify
        for (int digit = 0; digit < TIMER_DIGITS; digit++) {
            assertDigit(pixels, renderer, digit, 0);
        }
    }

    private void assertDigit(
        final int[] pixels,
        final TestRenderer renderer,
        final int position,
        final int value
    ) {
        final int[] glyph = renderer.pixels(renderer.digitGlyph(value));
        final int[] cell = cell(pixels, TIMER_X + position * CELL_WIDTH);
        for (int index = 0; index < cell.length; index++) {
            if (glyph[index] >>> 24 > 0) {
                assertThat(cell[index]).as("Digit %d, pixel %d", position, index).isEqualTo(glyph[index]);
            }
        }
    }

    private PlayerData player() {
        final PlayerData playerData = new PlayerData();
        playerData.setIdentity(MARIO.identity());
        return playerData;
    }

    private int[] timer(final int[] pixels) {
        final int width = TIMER_DIGITS * CELL_WIDTH;
        final int[] region = new int[width * CELL_HEIGHT];
        for (int row = 0; row < CELL_HEIGHT; row++) {
            System.arraycopy(pixels, (BOTTOM_Y + row) * HUD_WIDTH + TIMER_X, region, row * width, width);
        }
        return region;
    }

    private int[] cell(final int[] pixels, final int x) {
        final int[] region = new int[CELL_WIDTH * CELL_HEIGHT];
        for (int row = 0; row < CELL_HEIGHT; row++) {
            System.arraycopy(pixels, (BOTTOM_Y + row) * HUD_WIDTH + x, region, row * CELL_WIDTH, CELL_WIDTH);
        }
        return region;
    }

    private record TestRenderer(ImageResource baseImage, boolean timerAlwaysShown) implements HeadsUpDisplayRenderer {
        @Override
        public ImageResource getBaseImage() {
            return baseImage;
        }

        @Override
        public boolean isTimerAlwaysShown() {
            return timerAlwaysShown;
        }

        @Override
        public GameEngine getGameEngine() {
            return null;
        }
    }
}
