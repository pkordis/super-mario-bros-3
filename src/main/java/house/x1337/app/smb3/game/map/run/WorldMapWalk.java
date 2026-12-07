package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.MOVE_CURSOR;

/**
 * The player's walk on a world map, one tick at a time: a step crosses the path cell next to the player and lands
 * two cells away. A held direction steps again after a pause, then without one. A cell that blocks passage lets the
 * player leave only the way they came in. See kb/world-map-runtime.md, "Walking the paths".
 */
@Getter
public final class WorldMapWalk {
    static final int STEP_CELLS = 2;
    static final int PIXELS_PER_TICK = 2;
    static final int HOLD_REPEAT_TICKS = 24;
    static final int RELEASED = -1;

    private final Coordinates coordinates;

    private int pixelsLeft;
    private WorldMapDirection heading;
    private WorldMapDirection lastStep;
    private Coordinates stepStart;
    private int holdTicks = RELEASED;

    public WorldMapWalk(final Coordinates startPixel) {
        coordinates = Coordinates.of(startPixel.x(), startPixel.y());
    }

    /** @return the sound this tick asks for: a step starting, or a bump against a way that cannot be taken */
    public Optional<SoundEffect> tick(
        final WorldMapPad pad,
        final WorldMapGround ground
    ) {
        if (isMoving()) {
            advance();
            return Optional.empty();
        }
        countHold(pad);
        SoundEffect sound = pad.directionPressed() ? BLOCK : null;
        final boolean heldOnward = pad.isHeld() && !pad.single().map(this::isWayBack).orElse(false);
        if (!(ground.blocksPassage(cell()) && heldOnward) && tryToStep(pad, ground)) {
            sound = MOVE_CURSOR;
            advance();
        }
        return Optional.ofNullable(sound);
    }

    public boolean isMoving() {
        return pixelsLeft > 0;
    }

    /** The cell the player stands on, or set off from while a step is under way. */
    public Coordinates cell() {
        return coordinates.fromTileSpriteSize();
    }

    /** Forgets a held direction, as after a level, so the next step waits for a new press. */
    public void stand() {
        pixelsLeft = 0;
        holdTicks = RELEASED;
    }

    public void returnToStepStart() {
        if (stepStart != null) {
            coordinates.add(stepStart.x() - coordinates.x(), stepStart.y() - coordinates.y());
        }
        stand();
    }

    private void countHold(final WorldMapPad pad) {
        if (holdTicks != HOLD_REPEAT_TICKS) {
            holdTicks++;
        }
        if (!pad.isHeld()) {
            holdTicks = RELEASED;
        }
    }

    private boolean isWayBack(final WorldMapDirection direction) {
        return lastStep != null && direction == lastStep.reverse();
    }

    private boolean tryToStep(
        final WorldMapPad pad,
        final WorldMapGround ground
    ) {
        if (holdTicks != 0 && holdTicks != HOLD_REPEAT_TICKS) {
            return false;
        }
        final Optional<WorldMapDirection> direction = pad.single();
        if (direction.isEmpty()) {
            return false;
        }
        final Coordinates crossed = direction.get().next(cell(), 1);
        if (!ground.isWalkable(crossed) || !ground.isOnTheMap(direction.get().next(cell(), STEP_CELLS))) {
            return false;
        }
        heading = direction.get();
        lastStep = heading;
        stepStart = cell().toTileSpriteSize();
        pixelsLeft = STEP_CELLS * TILE_SPRITE_SIZE;
        return true;
    }

    private void advance() {
        pixelsLeft -= PIXELS_PER_TICK;
        coordinates.add(
            heading.getDx() * PIXELS_PER_TICK,
            heading.getDy() * PIXELS_PER_TICK
        );
    }
}
