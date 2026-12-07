package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.enumeration.SoundEffect.HAMMER_BRO_MOVEMENT;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.FORBIDDEN;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.MARCH_OVER;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.LEFT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;

/**
 * The brothers of a run and how they patrol the map, one tick at a time. While the player walks they sway about their
 * cells. After a turn the player loses they march along the paths, two cells a leg, and the player waits until they
 * have settled. See kb/world-map-runtime.md, "Hammer Bros. on the map".
 */
public final class WorldMapPatrol {
    static final int FRAME_TICKS = 8;
    static final int MARCHING_FRAME_TICKS = 4;
    static final int MARCH_PIXELS_PER_TICK = 1;
    static final int MARCH_SOUND_TICKS = 16;
    static final int RANDOM_TRIES = 3;
    static final int SETTLE_TICKS = 8;
    static final int SWAY_HALF = 16;
    static final int SWAY_PHASE_AFTER_A_MARCH = 8;
    static final int SWAY_PIXELS = 8;
    static final int SWAY_POSITIONS = 32;
    static final int SWAY_TICKS = 4;

    @Getter
    private final List<WorldMapBrother> brothers;
    private final Set<Coordinates> stillNpcCells;
    private final WorldMapPatrolGround ground;
    private final RandomGenerator random;

    private int ticks;
    private int swayPhase;
    private boolean marchDue;
    private boolean marching;
    private int settleTicksLeft;

    public WorldMapPatrol(
        final List<WorldMapBrother> brothers,
        final Set<Coordinates> stillNpcCells,
        final WorldMapPatrolGround ground,
        final RandomGenerator random
    ) {
        this.brothers = List.copyOf(brothers);
        this.stillNpcCells = Set.copyOf(stillNpcCells);
        this.ground = ground;
        this.random = random;
        activeBrothers().forEach(this::sway);
    }

    /** From a lost turn until the brothers have marched and settled: the player can neither walk nor enter. */
    public boolean holdsThePlayer() {
        return marchDue || marching || settleTicksLeft > 0;
    }

    /** The brothers march on the next tick, if any is left on the map. */
    public void marchAfterTheTurn() {
        marchDue = !activeBrothers().isEmpty();
    }

    /** @return the march sound, on the ticks a march plays it */
    public Optional<SoundEffect> tick(final Coordinates playerCell) {
        ticks++;
        if (marchDue) {
            marchDue = false;
            startTheMarch(playerCell);
        }
        if (marching) {
            return march(playerCell);
        }
        if (settleTicksLeft > 0) {
            settleTicksLeft--;
            return Optional.empty();
        }
        if (ticks % SWAY_TICKS == 0) {
            swayPhase = (swayPhase + 1) % SWAY_POSITIONS;
        }
        activeBrothers().forEach(this::sway);
        return Optional.empty();
    }

    public int frameOf(final WorldMapBrother brother) {
        final int frameTicks = marching && brother.isMarching() ? MARCHING_FRAME_TICKS : FRAME_TICKS;
        return ticks / frameTicks % 2;
    }

    /** The brother the player meets standing exactly on his cell, unless the brothers are holding the player. */
    public Optional<WorldMapBrother> findMetBy(final Coordinates playerPixel) {
        if (holdsThePlayer()) {
            return Optional.empty();
        }
        return activeBrothers().stream()
            .filter(brother -> brother.getCell().toTileSpriteSize().equals(playerPixel))
            .findFirst();
    }

    public Optional<WorldMapBrother> findBrotherOf(final Level level) {
        return brothers.stream()
            .filter(brother -> brother.getLevel().filter(level::equals).isPresent())
            .findFirst();
    }

    public List<WorldMapBrother> activeBrothers() {
        return brothers.stream().filter(brother -> !brother.isDefeated()).toList();
    }

    private void sway(final WorldMapBrother brother) {
        final int position = brother.isSwayMirrored() ? swayPhase ^ SWAY_HALF : swayPhase;
        final int offset = position < SWAY_HALF ? position - SWAY_PIXELS : SWAY_HALF + SWAY_PIXELS - position;
        final boolean firstHalf = swayPhase < SWAY_HALF;
        brother.sway(offset, firstHalf != brother.isSwayMirrored() ? RIGHT : LEFT);
    }

    private void startTheMarch(final Coordinates playerCell) {
        activeBrothers().stream()
            .filter(brother -> !brother.isOn(playerCell))
            .forEach(brother -> startALeg(brother, brother.wayBack()));
        marching = activeBrothers().stream().anyMatch(WorldMapBrother::isMarching);
        if (!marching) {
            settle();
        }
    }

    private Optional<SoundEffect> march(final Coordinates playerCell) {
        final boolean sounds = ticks % MARCH_SOUND_TICKS == 0;
        for (final WorldMapBrother brother : activeBrothers()) {
            if (brother.isMarching() && brother.advance(MARCH_PIXELS_PER_TICK)) {
                land(brother, playerCell);
            }
        }
        marching = activeBrothers().stream().anyMatch(WorldMapBrother::isMarching);
        if (!marching) {
            settle();
        }
        return sounds ? Optional.of(HAMMER_BRO_MOVEMENT) : Optional.empty();
    }

    private void land(
        final WorldMapBrother brother,
        final Coordinates playerCell
    ) {
        if (brother.isOn(playerCell)) {
            return;
        }
        if (ground.brotherLandingOn(brother.getCell()) == MARCH_OVER && startALeg(brother, brother.wayBack())) {
            return;
        }
        final List<WorldMapBrother> standingThere = activeBrothers().stream()
            .filter(other -> other != brother && !other.isMarching() && other.isOn(brother.getCell()))
            .toList();
        if (standingThere.isEmpty() && !stillNpcCells.contains(brother.getCell())) {
            return;
        }
        startALeg(brother, brother.wayBack());
        standingThere.forEach(other -> startALeg(other, other.wayBack()));
    }

    /** Tries random ways other than back, then back; a brother with no way to go stays where he is. */
    private boolean startALeg(
        final WorldMapBrother brother,
        final WorldMapDirection back
    ) {
        final List<WorldMapDirection> onward = Arrays.stream(WorldMapDirection.values())
            .filter(direction -> direction != back)
            .toList();
        for (int tries = 0; tries < RANDOM_TRIES; tries++) {
            final WorldMapDirection direction = onward.get(random.nextInt(onward.size()));
            if (canTake(brother, direction)) {
                brother.startLeg(direction);
                return true;
            }
        }
        if (canTake(brother, back)) {
            brother.startLeg(back);
            return true;
        }
        return false;
    }

    private boolean canTake(
        final WorldMapBrother brother,
        final WorldMapDirection direction
    ) {
        return ground.isWalkable(direction.next(brother.getCell(), 1))
            && ground.brotherLandingOn(direction.next(brother.getCell(), WorldMapBrother.LEG_CELLS)) != FORBIDDEN;
    }

    private void settle() {
        marching = false;
        activeBrothers().forEach(WorldMapBrother::standOnTheCell);
        swayPhase = SWAY_PHASE_AFTER_A_MARCH;
        settleTicksLeft = SETTLE_TICKS;
    }
}
