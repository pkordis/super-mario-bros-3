package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import java.util.List;
import java.util.Optional;

/** What a treasure box needs from the scene it drops into. */
public interface TreasureBoxSurroundings {
    Optional<LevelScenePlayer> findPlayerTouching(AxisAlignedBoundingBox bounds);
    boolean isGroundAt(Coordinates cell);
    void grant(ItemType reward);
    void mirrorBoxSpawnsIfNeeded(List<TreasureBox> boxes);
    void play(SoundEffect sound);
    void puffAt(PixelPosition topLeft);
    void stopTheClock();
}
