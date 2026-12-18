package house.x1337.app.smb3.game.hud;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.InventoryItemLook;
import house.x1337.app.smb3.enumeration.ItemType;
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
import java.util.Arrays;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.HUD_HEIGHT;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayFontRenderer.HUD_WIDTH;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.FIRST_ITEM_X;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.ITEM_SPACING;
import static house.x1337.app.smb3.game.hud.HeadsUpDisplayRenderer.TOP_Y;
import static house.x1337.app.smb3.game.hud.InventoryPanel.FLIP_FRAMES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

/**
 * The status bar flips over to the inventory: its frame, and the items of the bank shown in their slots, the selected
 * one in full colour and the rest as silhouettes. The test item is a mushroom, red with one black pixel, its second; its
 * silhouette is filled, so a slot that is not selected is all black.
 */
class HeadsUpDisplayInventoryRenderingTest {
    private static final int ITEM_COLOUR = 0xFFFF0000;
    private static final int OUTLINE = 0xFF000000;

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private TestRenderer renderer;
    private int[] statusPixels;
    private int[] inventoryPixels;

    @BeforeEach
    void prepare() throws IOException {
        staticBeanFactory = mockStatic(
            StaticBeanFactory.class,
            invocation -> invocation.<Class<?>>getArgument(0).getDeclaredConstructor().newInstance()
        );
        statusPixels = read("hud/hud_base.png");
        inventoryPixels = read("hud/inventory_base.png");
        renderer = new TestRenderer(
            ImageResource.fromData(statusPixels.clone(), HUD_WIDTH, HUD_HEIGHT),
            ImageResource.fromData(inventoryPixels.clone(), HUD_WIDTH, HUD_HEIGHT)
        );
        renderer.initFontRenderer();
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The open inventory shows the selected item in full colour and the others as silhouettes, 24 px apart")
    void theOpenInventoryShowsTheBanksItems() {
        // Prepare
        final PlayerData playerData = player();
        playerData.getInventory().add(SUPER_MUSHROOM);
        playerData.getInventory().add(SUPER_MUSHROOM);
        final InventoryPanel panel = openPanel();

        // Execute
        final int[] pixels = renderer.renderBarToPixels(playerData, panel);

        // Verify
        final int second = TOP_Y * HUD_WIDTH + FIRST_ITEM_X + ITEM_SPACING;
        assertThat(pixels[TOP_Y * HUD_WIDTH + FIRST_ITEM_X]).as("The selected item").isEqualTo(ITEM_COLOUR);
        assertThat(pixels[TOP_Y * HUD_WIDTH + FIRST_ITEM_X + 1]).isEqualTo(OUTLINE);
        assertThat(pixels[second]).as("The filled silhouette's body").isEqualTo(OUTLINE);
        assertThat(pixels[second + 1]).as("The silhouette's black pixel").isEqualTo(OUTLINE);
        assertThat(pixels[TOP_Y * HUD_WIDTH + FIRST_ITEM_X + 2 * ITEM_SPACING])
            .as("The third slot is empty")
            .isEqualTo(inventoryPixels[TOP_Y * HUD_WIDTH + FIRST_ITEM_X + 2 * ITEM_SPACING]);
        assertThat(pixels[8 * HUD_WIDTH + 100])
            .as("The inventory's frame")
            .isEqualTo(inventoryPixels[8 * HUD_WIDTH + 100]);
    }

    @Test
    @DisplayName("A closed panel draws the status bar, and the first frame of a flip blanks its top row")
    void aFlipStartsByBlankingTheTopRow() {
        // Prepare
        final PlayerData playerData = player();
        final InventoryPanel panel = new InventoryPanel();
        final int[] closed = renderer.renderBarToPixels(playerData, panel);
        panel.toggle();
        panel.tick();

        // Execute
        final int[] pixels = renderer.renderBarToPixels(playerData, panel);

        // Verify
        assertThat(closed).isEqualTo(renderer.renderToPixels(playerData));
        assertThat(Arrays.copyOfRange(pixels, 8 * HUD_WIDTH, 16 * HUD_WIDTH)).containsOnly(0xFF000000);
        assertThat(pixels[20 * HUD_WIDTH + 100])
            .as("The rest is still the status bar")
            .isEqualTo(closed[20 * HUD_WIDTH + 100]);
    }

    private InventoryPanel openPanel() {
        final InventoryPanel panel = new InventoryPanel();
        panel.toggle();
        for (int frame = 0; frame < FLIP_FRAMES; frame++) {
            panel.tick();
        }
        return panel;
    }

    private PlayerData player() {
        final PlayerData playerData = new PlayerData();
        playerData.setIdentity(MARIO.identity());
        return playerData;
    }

    private int[] read(final String resource) throws IOException {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            final BufferedImage image = ImageIO.read(input);
            return image.getRGB(0, 0, HUD_WIDTH, HUD_HEIGHT, null, 0, HUD_WIDTH);
        }
    }

    private record TestRenderer(ImageResource baseImage, ImageResource inventoryBaseImage)
        implements HeadsUpDisplayRenderer {
        @Override
        public ImageResource getBaseImage() {
            return baseImage;
        }

        @Override
        public ImageResource getInventoryBaseImage() {
            return inventoryBaseImage;
        }

        @Override
        public Optional<int[]> findItemPicture(
            final ItemType item,
            final InventoryItemLook look
        ) {
            final int[] picture = new int[16 * 16];
            Arrays.fill(picture, ITEM_COLOUR);
            picture[1] = OUTLINE;
            return Optional.of(look.render(picture, item));
        }

        @Override
        public GameEngine getGameEngine() {
            return null;
        }
    }
}
