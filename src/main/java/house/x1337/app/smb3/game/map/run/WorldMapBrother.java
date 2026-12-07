package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.LEFT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;

/**
 * A Hammer Bro. or one of his brothers on the running map: the cell he stands on, where he is drawn, the way he
 * faces, the way he last went (swaying or marching), the leg of a march under way and the Level fought on meeting
 * him. {@link WorldMapPatrol} moves him.
 */
@Getter
public final class WorldMapBrother {
    static final int LEG_CELLS = 2;

    private final WorldMapNpc npc;
    private final boolean swayMirrored;
    private final Coordinates pixel;
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.PACKAGE)
    private Level level;
    private Coordinates cell;
    private WorldMapDirection facing = RIGHT;
    private WorldMapDirection heading = RIGHT;
    private int pixelsLeft;
    private boolean defeated;

    public WorldMapBrother(final WorldMapNpc npc, final boolean swayMirrored) {
        this.npc = npc;
        this.swayMirrored = swayMirrored;
        this.pixel = npc.cell().toTileSpriteSize();
        this.cell = npc.cell();
    }

    public Optional<Level> getLevel() {
        return Optional.ofNullable(level);
    }

    public boolean isMarching() {
        return pixelsLeft > 0;
    }

    public boolean isOn(final Coordinates otherCell) {
        return cell.equals(otherCell);
    }

    WorldMapDirection wayBack() {
        return heading.reverse();
    }

    void sway(final int offset, final WorldMapDirection way) {
        moveTo(cell.x() * TILE_SPRITE_SIZE + offset, cell.y() * TILE_SPRITE_SIZE);
        facing = way;
        heading = way;
    }

    void startLeg(final WorldMapDirection direction) {
        heading = direction;
        facing = direction == RIGHT ? RIGHT : LEFT;
        pixelsLeft = LEG_CELLS * TILE_SPRITE_SIZE;
    }

    /** @return {@code true} on the tick the leg ends, the brother then standing on the cell it led to */
    boolean advance(final int pixels) {
        pixel.add(heading.getDx() * pixels, heading.getDy() * pixels);
        pixelsLeft -= pixels;
        if (pixelsLeft > 0) {
            return false;
        }
        pixelsLeft = 0;
        cell = heading.next(cell, LEG_CELLS);
        return true;
    }

    void standOnTheCell() {
        moveTo(cell.x() * TILE_SPRITE_SIZE, cell.y() * TILE_SPRITE_SIZE);
    }

    void defeat() {
        defeated = true;
        pixelsLeft = 0;
    }

    private void moveTo(
        final int x,
        final int y
    ) {
        pixel.add(x - pixel.x(), y - pixel.y());
    }
}
