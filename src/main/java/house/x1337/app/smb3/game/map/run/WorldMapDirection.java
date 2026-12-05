package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum WorldMapDirection {
    RIGHT(1, 0),
    LEFT(-1, 0),
    DOWN(0, 1),
    UP(0, -1);

    private final int dx;
    private final int dy;

    public WorldMapDirection reverse() {
        return switch (this) {
            case RIGHT -> LEFT;
            case LEFT -> RIGHT;
            case DOWN -> UP;
            case UP -> DOWN;
        };
    }

    public Coordinates next(
        final Coordinates cell,
        final int cells
    ) {
        return Coordinates.of(cell.x() + dx * cells, cell.y() + dy * cells);
    }
}
