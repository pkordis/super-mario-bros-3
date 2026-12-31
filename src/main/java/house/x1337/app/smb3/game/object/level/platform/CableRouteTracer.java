package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.model.game.Coordinates;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.abs;
import static java.lang.Math.floorDiv;
import static java.lang.Math.max;
import static java.lang.Math.round;

/**
 * Follows a cable from the cable tile under a platform's center, tile by tile, to both of its ends, or around it when
 * it comes back to that tile. Each cable tile is one piece of line between two ends. Two tiles join when an end of
 * each is within {@value #JOIN_REACH_PIXELS} px of the other, so cable art that does not quite meet at a tile's edge
 * still joins. An end with no join has a cog when a cog's cell is within {@value #JOIN_REACH_PIXELS} px of it, and is
 * free otherwise. The cable under the center is looked for up to {@value #SEARCH_REACH_PIXELS} px from it on each
 * axis. See kb/wooden-platform.md, "Cable-bound platforms".
 */
public final class CableRouteTracer {
    static final int JOIN_REACH_PIXELS = 3;
    static final int SEARCH_REACH_PIXELS = 16;

    /** The cable nearest {@code center}, a level pixel; empty when none is in reach. */
    public Optional<CableRoute> trace(final CableNetwork network, final Coordinates center) {
        final Map<Coordinates, List<Coordinates>> pieces = new HashMap<>();
        final Optional<Coordinates> seed = findNearestCable(network, center);
        if (seed.isEmpty()) {
            return Optional.empty();
        }
        final Coordinates startCell = cellOf(seed.get());
        final List<Coordinates> startPiece = pieceIn(network, pieces, startCell);
        final Set<Coordinates> visited = new HashSet<>();
        visited.add(startCell);
        final Walk forward = walk(network, pieces, startCell, startPiece.getLast(), startPiece.getFirst(), visited);
        final Walk backward = forward.closed()
            ? new Walk(List.of(), false)
            : walk(network, pieces, startCell, startPiece.getFirst(), null, visited);

        final List<Coordinates> pixels = new ArrayList<>();
        for (final List<Coordinates> piece : backward.pieces().reversed()) {
            piece.reversed().forEach(pixel -> append(pixels, pixel));
        }
        startPiece.forEach(pixel -> append(pixels, pixel));
        forward.pieces().forEach(piece -> piece.forEach(pixel -> append(pixels, pixel)));
        if (forward.closed()) {
            pixels.addAll(bridge(pixels.getLast(), pixels.getFirst()));
        }
        final List<Coordinates> points = leftEndFirst(cutCorners(pixels), forward.closed());
        final boolean open = !forward.closed();
        return Optional.of(new CableRoute(
            points,
            indexNearest(points, seed.get()),
            forward.closed(),
            open && hasCogNear(network::isCogAt, points.getFirst()),
            open && hasCogNear(network::isCogAt, points.getLast()),
            open && (hasCogNear(network::isAutoStartCogAt, points.getFirst())
                || hasCogNear(network::isAutoStartCogAt, points.getLast()))
        ));
    }

    /** The cable tiles joined one after the other, each in the order it is crossed, and whether they came back. */
    private record Walk(List<List<Coordinates>> pieces, boolean closed) {
    }

    /** A cable tile joined to an end, the tile's piece ordered from the joined end on. */
    private record Join(Coordinates cell, List<Coordinates> piece) {
    }

    /**
     * Walks the joined tiles from {@code exit}, an end of {@code startCell}'s piece. When {@code startEntry} is given,
     * a walk that comes back to it closes the loop.
     */
    private Walk walk(
        final CableNetwork network,
        final Map<Coordinates, List<Coordinates>> pieces,
        final Coordinates startCell,
        final Coordinates exit,
        final Coordinates startEntry,
        final Set<Coordinates> visited
    ) {
        final List<List<Coordinates>> walked = new ArrayList<>();
        Coordinates cell = startCell;
        Coordinates end = exit;
        while (true) {
            final Optional<Join> join = findJoin(network, pieces, cell, end, startCell, startEntry, visited);
            if (join.isEmpty()) {
                return new Walk(walked, false);
            }
            if (join.get().cell().equals(startCell)) {
                return new Walk(walked, true);
            }
            visited.add(join.get().cell());
            walked.add(join.get().piece());
            cell = join.get().cell();
            end = join.get().piece().getLast();
        }
    }

    /**
     * The unvisited cable tile with an end nearest {@code end}, within reach, never one under a cog; the start tile only
     * by {@code startEntry}, and only once the walk has left it.
     */
    private Optional<Join> findJoin(
        final CableNetwork network,
        final Map<Coordinates, List<Coordinates>> pieces,
        final Coordinates cell,
        final Coordinates end,
        final Coordinates startCell,
        final Coordinates startEntry,
        final Set<Coordinates> visited
    ) {
        Join nearest = null;
        int nearestDistance = JOIN_REACH_PIXELS + 1;
        for (final Coordinates candidate : cellsAround(end)) {
            if (candidate.equals(cell)) {
                continue;
            }
            if (candidate.equals(startCell)) {
                if (startEntry != null && distance(end, startEntry) < nearestDistance) {
                    nearest = new Join(startCell, List.of());
                    nearestDistance = distance(end, startEntry);
                }
                continue;
            }
            if (visited.contains(candidate) || network.isCogAt(candidate)) {
                continue;
            }
            final List<Coordinates> piece = pieceIn(network, pieces, candidate);
            if (piece.isEmpty()) {
                continue;
            }
            if (distance(end, piece.getFirst()) < nearestDistance) {
                nearest = new Join(candidate, piece);
                nearestDistance = distance(end, piece.getFirst());
            }
            if (distance(end, piece.getLast()) < nearestDistance) {
                nearest = new Join(candidate, piece.reversed());
                nearestDistance = distance(end, piece.getLast());
            }
        }
        return Optional.ofNullable(nearest);
    }

    /**
     * The cable pixels of {@code cell} in order along the line: from one of the two pixels farthest apart, by distance
     * from it.
     */
    private List<Coordinates> pieceIn(
        final CableNetwork network,
        final Map<Coordinates, List<Coordinates>> pieces,
        final Coordinates cell
    ) {
        return pieces.computeIfAbsent(cell, key -> {
            final List<Coordinates> pixels = new ArrayList<>(network.cablePixelsIn(key));
            if (pixels.size() < 2) {
                return List.copyOf(pixels);
            }
            Coordinates first = pixels.getFirst();
            long farthest = -1;
            for (final Coordinates one : pixels) {
                for (final Coordinates other : pixels) {
                    if (squaredDistance(one, other) > farthest) {
                        farthest = squaredDistance(one, other);
                        first = one;
                    }
                }
            }
            final Coordinates from = first;
            pixels.sort(Comparator
                .comparingLong((Coordinates pixel) -> squaredDistance(from, pixel))
                .thenComparingInt(Coordinates::y)
                .thenComparingInt(Coordinates::x));
            return List.copyOf(pixels);
        });
    }

    private Optional<Coordinates> findNearestCable(final CableNetwork network, final Coordinates center) {
        Coordinates nearest = null;
        long nearestDistance = Long.MAX_VALUE;
        final int firstRow = floorDiv(center.y() - SEARCH_REACH_PIXELS, TILE_SPRITE_SIZE);
        final int lastRow = floorDiv(center.y() + SEARCH_REACH_PIXELS - 1, TILE_SPRITE_SIZE);
        final int firstColumn = floorDiv(center.x() - SEARCH_REACH_PIXELS, TILE_SPRITE_SIZE);
        final int lastColumn = floorDiv(center.x() + SEARCH_REACH_PIXELS - 1, TILE_SPRITE_SIZE);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                for (final Coordinates pixel : network.cablePixelsIn(of(column, row))) {
                    final boolean inReach = pixel.x() >= center.x() - SEARCH_REACH_PIXELS
                        && pixel.x() < center.x() + SEARCH_REACH_PIXELS
                        && pixel.y() >= center.y() - SEARCH_REACH_PIXELS
                        && pixel.y() < center.y() + SEARCH_REACH_PIXELS;
                    if (inReach && squaredDistance(center, pixel) < nearestDistance) {
                        nearest = pixel;
                        nearestDistance = squaredDistance(center, pixel);
                    }
                }
            }
        }
        return Optional.ofNullable(nearest);
    }

    /** Adds {@code pixel} after the last one, with the pixels of a straight line across any gap between them. */
    private void append(final List<Coordinates> pixels, final Coordinates pixel) {
        if (!pixels.isEmpty()) {
            if (pixels.getLast().equals(pixel)) {
                return;
            }
            pixels.addAll(bridge(pixels.getLast(), pixel));
        }
        pixels.add(pixel);
    }

    /** The pixels of a straight line strictly between {@code from} and {@code to}, each next to the one before. */
    private List<Coordinates> bridge(final Coordinates from, final Coordinates to) {
        final List<Coordinates> between = new ArrayList<>();
        final int dx = to.x() - from.x();
        final int dy = to.y() - from.y();
        final int steps = max(abs(dx), abs(dy));
        for (int step = 1; step < steps; step++) {
            between.add(of(
                from.x() + (int) round((double) dx * step / steps),
                from.y() + (int) round((double) dy * step / steps)
            ));
        }
        return between;
    }

    /** Drops each pixel its two neighbors can do without, so that a staircase is crossed diagonally. */
    private List<Coordinates> cutCorners(final List<Coordinates> pixels) {
        final List<Coordinates> points = new ArrayList<>();
        points.add(pixels.getFirst());
        for (int index = 1; index < pixels.size(); index++) {
            final boolean last = index == pixels.size() - 1;
            if (last || !touches(points.getLast(), pixels.get(index + 1))) {
                points.add(pixels.get(index));
            }
        }
        return points;
    }

    /** An open cable from its left end, or its upper end when both are as far left; a loop as it is. */
    private List<Coordinates> leftEndFirst(final List<Coordinates> points, final boolean loop) {
        final Coordinates first = points.getFirst();
        final Coordinates last = points.getLast();
        final boolean lastFirst = last.x() < first.x() || (last.x() == first.x() && last.y() < first.y());
        return !loop && lastFirst ? points.reversed() : points;
    }

    private boolean hasCogNear(final Predicate<Coordinates> cogAt, final Coordinates end) {
        return cellsAround(end).stream().anyMatch(cogAt);
    }

    /** The cells within reach of {@code pixel}, its own included. */
    private List<Coordinates> cellsAround(final Coordinates pixel) {
        final List<Coordinates> cells = new ArrayList<>();
        for (int row = floorDiv(pixel.y() - JOIN_REACH_PIXELS, TILE_SPRITE_SIZE);
             row <= floorDiv(pixel.y() + JOIN_REACH_PIXELS, TILE_SPRITE_SIZE); row++) {
            for (int column = floorDiv(pixel.x() - JOIN_REACH_PIXELS, TILE_SPRITE_SIZE);
                 column <= floorDiv(pixel.x() + JOIN_REACH_PIXELS, TILE_SPRITE_SIZE); column++) {
                cells.add(of(column, row));
            }
        }
        return cells;
    }

    private Coordinates cellOf(final Coordinates pixel) {
        return of(floorDiv(pixel.x(), TILE_SPRITE_SIZE), floorDiv(pixel.y(), TILE_SPRITE_SIZE));
    }

    private boolean touches(final Coordinates one, final Coordinates other) {
        return !one.equals(other) && distance(one, other) <= 1;
    }

    /** The number of pixel steps, sideways or diagonal, from one pixel to the other. */
    private int distance(final Coordinates one, final Coordinates other) {
        return max(abs(one.x() - other.x()), abs(one.y() - other.y()));
    }

    private long squaredDistance(final Coordinates one, final Coordinates other) {
        final long dx = one.x() - other.x();
        final long dy = one.y() - other.y();
        return dx * dx + dy * dy;
    }

    private int indexNearest(final List<Coordinates> points, final Coordinates pixel) {
        int nearest = 0;
        for (int index = 1; index < points.size(); index++) {
            if (squaredDistance(points.get(index), pixel) < squaredDistance(points.get(nearest), pixel)) {
                nearest = index;
            }
        }
        return nearest;
    }
}
