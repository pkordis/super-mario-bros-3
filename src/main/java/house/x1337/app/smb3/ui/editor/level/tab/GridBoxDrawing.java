package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.game.PixelArea;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.GameConstants.TILE_SCALE;

/** Boxes drawn over the editor grid: the borders of placed objects, previews and refusals. */
public interface GridBoxDrawing {
    default Rectangle pixelBox(final MultiTileArea cells) {
        return pixelBox(cells.toPixelArea());
    }

    /** The editor pixels showing {@code area}, which is in level pixels. */
    default Rectangle pixelBox(final PixelArea area) {
        return new Rectangle(
            area.x() * TILE_SCALE,
            area.y() * TILE_SCALE,
            area.width() * TILE_SCALE,
            area.height() * TILE_SCALE
        );
    }

    /** Draws {@code image} filling {@code box}, flipped vertically when {@code upsideDown}. */
    default void drawImageIn(
        final Graphics2D graphics,
        final BufferedImage image,
        final Rectangle box,
        final boolean upsideDown
    ) {
        final int top = upsideDown ? image.getHeight() : 0;
        final int bottom = upsideDown ? 0 : image.getHeight();
        graphics.drawImage(
            image,
            box.x,
            box.y,
            box.x + box.width,
            box.y + box.height,
            0,
            top,
            image.getWidth(),
            bottom,
            null
        );
    }

    /** A 4 px border drawn just inside {@code box}. */
    default void drawBorder(
        final Graphics2D graphics,
        final Paint paint,
        final Rectangle box
    ) {
        graphics.setPaint(paint);
        graphics.setStroke(new BasicStroke(4f));
        graphics.drawRect(box.x + 2, box.y + 2, box.width - 4, box.height - 4);
    }
}
