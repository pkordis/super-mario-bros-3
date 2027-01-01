package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Whole rows of floor, a player who touches whatever is set, and a record of every puff, sound, stop and grant. */
final class FakeTreasureBoxSurroundings implements TreasureBoxSurroundings {
    final Set<Integer> floorRows = new HashSet<>();
    final List<PixelPosition> puffs = new ArrayList<>();
    final List<SoundEffect> sounds = new ArrayList<>();
    final List<ItemType> granted = new ArrayList<>();
    LevelScenePlayer touchingPlayer;
    int clockStops;

    @Override
    public boolean isGroundAt(final Coordinates cell) {
        return floorRows.contains(cell.y());
    }

    @Override
    public Optional<LevelScenePlayer> findPlayerTouching(final AxisAlignedBoundingBox bounds) {
        return Optional.ofNullable(touchingPlayer);
    }

    @Override
    public void puffAt(final PixelPosition topLeft) {
        puffs.add(topLeft);
    }

    @Override
    public void play(final SoundEffect sound) {
        sounds.add(sound);
    }

    @Override
    public void stopTheClock() {
        clockStops++;
    }

    @Override
    public void grant(final ItemType reward) {
        granted.add(reward);
    }

    @Override
    public void mirrorBoxSpawnsIfNeeded(final List<TreasureBox> boxes) {
        // No-op for tests
    }
}
