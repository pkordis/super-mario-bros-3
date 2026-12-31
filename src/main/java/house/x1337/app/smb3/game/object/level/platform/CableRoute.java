package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.model.game.Coordinates;

import java.util.List;

/**
 * One cable as the pixels a platform's center moves through, one a tick, each next to the one before (sideways or
 * diagonally). A loop's last pixel is next to its first. An open cable has two ends, each with a cog or free.
 *
 * @param points     the cable's pixels, in order
 * @param startIndex the index of the pixel the platform starts on
 * @param loop       whether the cable closes on itself
 * @param cogAtStart whether a cog sits at the first pixel's end (never for a loop)
 * @param cogAtEnd   whether a cog sits at the last pixel's end (never for a loop)
 * @param autoStart  whether a cog at one of the ends starts the platform without waiting to be stood on
 */
public record CableRoute(
    List<Coordinates> points,
    int startIndex,
    boolean loop,
    boolean cogAtStart,
    boolean cogAtEnd,
    boolean autoStart
) {
    public int size() {
        return points.size();
    }

    public Coordinates pointAt(final int index) {
        return points.get(index);
    }

    /** Whether a platform on this cable moves from the start, without waiting to be stood on. */
    public boolean startsAtOnce() {
        return loop || autoStart;
    }

    /**
     * The way along the points (1 forward, -1 backward) a platform on the start pixel first goes: the one leading
     * right, or down when both ways or neither leads sideways. On an open cable's end it is the only way there is.
     */
    public int firstDirection() {
        if (!loop && startIndex == 0) {
            return 1;
        }
        if (!loop && startIndex == points.size() - 1) {
            return -1;
        }
        final Coordinates forward = firstSidewaysPoint(1);
        final Coordinates backward = firstSidewaysPoint(-1);
        if (forward.x() != backward.x()) {
            return forward.x() > backward.x() ? 1 : -1;
        }
        return forward.y() >= backward.y() ? 1 : -1;
    }

    /**
     * The first point from the start pixel, going {@code direction}, that is not straight above or below it; the last
     * one reached when there is none, at the cable's end or halfway round a loop.
     */
    private Coordinates firstSidewaysPoint(final int direction) {
        final Coordinates start = points.get(startIndex);
        final int reach = loop ? points.size() / 2 : points.size();
        Coordinates point = start;
        for (int step = 1; step <= reach; step++) {
            final int index = startIndex + direction * step;
            if (!loop && (index < 0 || index >= points.size())) {
                break;
            }
            point = points.get(Math.floorMod(index, points.size()));
            if (point.x() != start.x()) {
                break;
            }
        }
        return point;
    }
}
