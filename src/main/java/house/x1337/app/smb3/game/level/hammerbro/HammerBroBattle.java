package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The end of a Hammer Bro battle: once no brother is left to beat, its treasure boxes drop in; once the last box's
 * item is given (at once when there is no box), the level completes {@value #END_WAIT_TICKS} ticks later. See
 * kb/hammer-bro-battle.md, "The battle's end".
 */
@Getter
@RequiredArgsConstructor
public final class HammerBroBattle {
    public static final int END_WAIT_TICKS = 96;

    private final LongSupplier unbeatenBrothers;
    private final LongSupplier activeBrothers;
    private final Supplier<List<TreasureBox>> boxesDropping;
    private final TreasureBoxSurroundings surroundings;
    private final Consumer<LevelScenePlayer> completion;

    private List<TreasureBox> boxes;
    private LevelScenePlayer lastCollector;
    private int endWaitTicks = -1;
    private boolean completed;

    public void tick() {
        if (completed) {
            return;
        }
        if (boxes == null) {
            if (unbeatenBrothers.getAsLong() > 0 || activeBrothers.getAsLong() > 0) {
                return;
            }
            boxes = List.copyOf(boxesDropping.get());
            surroundings.mirrorBoxSpawnsIfNeeded(boxes);
        }
        if (endWaitTicks < 0) {
            tickTheBoxes();
            return;
        }
        if (endWaitTicks > 0) {
            endWaitTicks--;
        }
        if (endWaitTicks == 0) {
            completed = true;
            if (lastCollector != null) {
                completion.accept(lastCollector);
            }
        }
    }

    public List<TreasureBox> getBoxes() {
        return boxes == null ? List.of() : boxes;
    }

    private void tickTheBoxes() {
        boolean allGranted = true;
        boolean allSoundsPlayed = true;
        boolean anyJustCollected = false;
        int notYetCollected = 0;

        for (final TreasureBox box : boxes) {
            final boolean grantedBefore = box.isGranted();
            final boolean waitingBefore = box.getPhase() == TreasureBox.Phase.WAITING;
            box.tick(surroundings);
            final boolean waitingAfter = box.getPhase() == TreasureBox.Phase.WAITING;
            if (!grantedBefore && box.isGranted()) {
                box.findCollector().ifPresent(player -> lastCollector = player);
            }
            if (waitingBefore && !waitingAfter) {
                anyJustCollected = true;
            }
            if (box.getPhase() == TreasureBox.Phase.WAITING) {
                notYetCollected++;
            }
            if (!box.isGranted()) {
                allGranted = false;
            }
            if (!box.isClearSoundPlayed()) {
                allSoundsPlayed = false;
            }
        }

        if (anyJustCollected && notYetCollected == 0) {
            surroundings.stopTheClock();
        }

        if (allGranted && allSoundsPlayed) {
            endWaitTicks = END_WAIT_TICKS;
        }
    }
}
