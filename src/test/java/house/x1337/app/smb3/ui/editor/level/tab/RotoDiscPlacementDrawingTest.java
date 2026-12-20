package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

/** A placed Roto-Disc's stamp stays on its pivot tile, and the start disc marks where the disc sets off from. */
class RotoDiscPlacementDrawingTest {
    private static final int TILE = 16 * TILE_SCALE;
    private static final Color STAMP = new Color(10, 200, 30);

    private final RotoDiscPlacementDrawing drawing = new RotoDiscPlacementDrawing() {
    };

    @Test
    @DisplayName("The stamp is drawn on the pivot tile and the start picture where the disc starts")
    void theStampStaysOnThePivot() {
        // Prepare
        final BufferedImage canvas = new BufferedImage(10 * TILE, 10 * TILE, TYPE_INT_ARGB);
        final Rectangle pivot = new Rectangle(5 * TILE, 5 * TILE, TILE, TILE);
        final RotoDiscStartPicture startPicture = new RotoDiscStartPicture();

        // Execute
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(RotoDiscStartPicture.class)).thenReturn(startPicture);
            final Graphics2D graphics = canvas.createGraphics();
            drawing.drawRotoDisc(graphics, stamp(), pivot, CLOCK_WISE);
            graphics.dispose();
        }

        // Verify
        assertThat(canvas.getRGB(pivot.x + TILE / 8, pivot.y + TILE / 8)).as("The stamp").isEqualTo(STAMP.getRGB());
        final BufferedImage disc = startPicture.getImage();
        final Rectangle start = new Rectangle(pivot.x - 48 * TILE_SCALE, pivot.y + 3 * TILE_SCALE, TILE, TILE);
        final int[] opaque = firstOpaquePixel(disc);
        final int scale = TILE / disc.getWidth();
        assertThat(canvas.getRGB(start.x + opaque[0] * scale + scale / 2, start.y + opaque[1] * scale + scale / 2))
            .as("The start picture")
            .isEqualTo(disc.getRGB(opaque[0], opaque[1]));
    }
    private BufferedImage stamp() {
        final BufferedImage stamp = new BufferedImage(16, 16, TYPE_INT_ARGB);
        final Graphics2D graphics = stamp.createGraphics();
        graphics.setColor(STAMP);
        graphics.fillRect(0, 0, 16, 16);
        graphics.dispose();
        return stamp;
    }

    private int[] firstOpaquePixel(final BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) == 255) {
                    return new int[] {x, y};
                }
            }
        }
        throw new AssertionError("The start picture is empty");
    }
}