package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.RotoDiscOrbit;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.Rectangle;

import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static java.lang.Math.cos;
import static java.lang.Math.round;
import static java.lang.Math.sin;
import static java.lang.Math.toRadians;

/**
 * A placed Roto-Disc on the editor grid: its stamp stays where it is placed, on the pivot tile, which gets a border and
 * a curved arrow showing which way the disc goes round. A disc ({@link RotoDiscStartPicture}) marks where it starts,
 * joined to the pivot by its radius.
 */
public interface RotoDiscPlacementDrawing extends GridBoxDrawing {
    Color ROTO_DISC_MARK = new Color(255, 140, 0);
    int ARROW_START_DEGREES = 90;
    int ARROW_SWEEP_DEGREES = 270;
    int ARROW_HEAD_DEGREES = 35;

    default void drawRotoDisc(
        final Graphics2D graphics,
        final Image stamp,
        final Rectangle pivot,
        final RotoDiscDirection direction
    ) {
        graphics.drawImage(stamp, pivot.x, pivot.y, pivot.width, pivot.height, null);
        final RotoDiscOrbit orbit = new RotoDiscOrbit(direction);
        final Rectangle start = new Rectangle(
            pivot.x + orbit.offsetX() * TILE_SCALE,
            pivot.y + orbit.offsetY() * TILE_SCALE,
            pivot.width,
            pivot.height
        );
        final Graphics2D marks = (Graphics2D) graphics.create();
        marks.setPaint(ROTO_DISC_MARK);
        marks.setStroke(new BasicStroke(2f));
        marks.drawLine((int) pivot.getCenterX(), (int) pivot.getCenterY(), (int) start.getCenterX(),
            (int) start.getCenterY());
        drawBorder(marks, ROTO_DISC_MARK, pivot);
        drawTurningArrow(marks, pivot, direction == CLOCK_WISE);
        marks.dispose();
        final RotoDiscStartPicture startPicture = getBean(RotoDiscStartPicture.class);
        final Image disc = startPicture == null ? null : startPicture.getImage();
        if (disc != null) {
            graphics.drawImage(disc, start.x, start.y, start.width, start.height, null);
        }
    }

    /** Three quarters of a circle inside the pivot tile, with its head pointing the way the disc goes round. */
    private void drawTurningArrow(
        final Graphics2D graphics,
        final Rectangle pivot,
        final boolean clockWise
    ) {
        final int radius = pivot.width / 4;
        final int centreX = (int) pivot.getCenterX();
        final int centreY = (int) pivot.getCenterY();
        final int sweep = clockWise ? -ARROW_SWEEP_DEGREES : ARROW_SWEEP_DEGREES;
        graphics.setStroke(new BasicStroke(2f));
        graphics.drawArc(centreX - radius, centreY - radius, 2 * radius, 2 * radius, ARROW_START_DEGREES, sweep);
        final double end = toRadians(ARROW_START_DEGREES + sweep);
        final int tipX = (int) round(centreX + radius * cos(end));
        final int tipY = (int) round(centreY - radius * sin(end));
        final double heading = end + toRadians(clockWise ? -90 : 90);
        final double size = radius * 0.9;
        final Polygon head = new Polygon();
        head.addPoint(tipX, tipY);
        for (final int side : new int[] {-1, 1}) {
            final double back = heading + Math.PI + side * toRadians(ARROW_HEAD_DEGREES);
            head.addPoint((int) round(tipX + size * cos(back)), (int) round(tipY - size * sin(back)));
        }
        graphics.fillPolygon(head);
    }
}
