package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.model.game.Coordinates;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floorDiv;

/** Cables drawn pixel by pixel, each cell's pixels being its cable tile, and cogs put on cells, for the cable tests. */
final class FakeCableNetwork implements CableNetwork {
    private final Set<Coordinates> pixels = new HashSet<>();
    private final Set<Coordinates> cogs = new HashSet<>();
    private final Set<Coordinates> autoStartCogs = new HashSet<>();

    @Override
    public List<Coordinates> cablePixelsIn(final Coordinates cell) {
        return pixels.stream()
            .filter(pixel -> floorDiv(pixel.x(), TILE_SPRITE_SIZE) == cell.x()
                && floorDiv(pixel.y(), TILE_SPRITE_SIZE) == cell.y())
            .toList();
    }

    @Override
    public boolean isCogAt(final Coordinates cell) {
        return cogs.contains(cell);
    }

    @Override
    public boolean isAutoStartCogAt(final Coordinates cell) {
        return autoStartCogs.contains(cell);
    }

    FakeCableNetwork pixel(final int x, final int y) {
        pixels.add(of(x, y));
        return this;
    }

    FakeCableNetwork horizontal(final int fromX, final int toX, final int y) {
        for (int x = fromX; x <= toX; x++) {
            pixel(x, y);
        }
        return this;
    }

    FakeCableNetwork vertical(final int x, final int fromY, final int toY) {
        for (int y = fromY; y <= toY; y++) {
            pixel(x, y);
        }
        return this;
    }

    /** The outline of a rectangle, corners included. */
    FakeCableNetwork rectangle(final int left, final int top, final int right, final int bottom) {
        return horizontal(left, right, top).horizontal(left, right, bottom).vertical(left, top, bottom)
            .vertical(right, top, bottom);
    }

    FakeCableNetwork cog(final int column, final int row) {
        cogs.add(of(column, row));
        return this;
    }

    /** A cog set to start the platform on its cable without waiting to be stood on. */
    FakeCableNetwork autoStartCog(final int column, final int row) {
        autoStartCogs.add(of(column, row));
        return cog(column, row);
    }

    /** A cable tile on {@code cell}, drawn by 16 rows of 16 characters, {@code #} for a cable pixel. */
    FakeCableNetwork tile(final int column, final int row, final String... lines) {
        for (int y = 0; y < lines.length; y++) {
            for (int x = 0; x < lines[y].length(); x++) {
                if (lines[y].charAt(x) == '#') {
                    pixel(column * TILE_SPRITE_SIZE + x, row * TILE_SPRITE_SIZE + y);
                }
            }
        }
        return this;
    }
}
