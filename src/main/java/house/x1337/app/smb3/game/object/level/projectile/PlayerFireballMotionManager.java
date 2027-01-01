package house.x1337.app.smb3.game.object.level.projectile;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.level.LevelSceneContext;
import house.x1337.app.smb3.game.level.hammerbro.HammerBroLevelScene;
import house.x1337.app.smb3.game.level.hammerbro.TreasureBox;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static java.lang.Math.floor;

/**
 * Owns Fire Mario's fireballs, in {@value #SLOT_COUNT} slots; a poof keeps its slot until it is over. The tick runs
 * after every object has moved and touched the players: the fireballs fly, meet the world and the objects, and then a
 * player who asked for a throw this tick gets one if a slot is free. See kb/fire-suit.md, "Throwing".
 */
@Singleton
@RequiredArgsConstructor
public final class PlayerFireballMotionManager implements MotionManager {
    public static final int SLOT_COUNT = 2;
    static final int OBJECT_SEARCH_HEIGHT_PIXELS = 48;
    static final int OBJECT_SEARCH_WIDTH_PIXELS = 32;

    private final List<PlayerFireball> slots = new ArrayList<>(Collections.nCopies(SLOT_COUNT, null));
    private final List<LevelScenePlayer> throwers = new ArrayList<>();
    @Getter
    private int animationTicks;

    /** @return the live fireballs and poofs, in slot order */
    public List<PlayerFireball> getActiveFireballs() {
        return slots.stream().filter(Objects::nonNull).toList();
    }

    @Override
    public void update() {
        // The tick is in postCollision, after every object has moved.
    }

    @Override
    public void postCollision() {
        animationTicks++;
        for (int slot = SLOT_COUNT - 1; slot >= 0; slot--) {
            final PlayerFireball fireball = slots.get(slot);
            if (fireball != null) {
                tick(slot, fireball);
            }
        }
        for (final LevelScenePlayer player : List.copyOf(throwers)) {
            if (player.canThrowFireball()) {
                throwFrom(player);
            }
        }
        throwers.clear();
    }

    /** Asks for a throw on this tick, made once the fireballs have moved if the player still may throw then. */
    public void requestThrow(final LevelScenePlayer player) {
        throwers.add(player);
    }

    /**
     * Throws a fireball from the player if a slot is free, and puts the player in the throwing pose.
     */
    public void throwFrom(final LevelScenePlayer player) {
        final int slot = freeSlot();
        if (slot < 0) {
            return;
        }
        final PlayerFireball fireball = new PlayerFireball(
            player.getGameEngine(),
            player.getPosition().getX(),
            player.getPosition().getY(),
            player.getOrientation().getHorizontal() == RIGHT
        );
        slots.set(slot, fireball);
        fireball.spawnIntoScene(animationTicks);
        player.throwFireball();
    }

    private void tick(
        final int slot,
        final PlayerFireball fireball
    ) {
        final GameEngine gameEngine = fireball.getGameEngine();
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        if (fireball.isPoofing()) {
            if (fireball.advancePoof(screen)) {
                remove(slot);
            } else {
                fireball.draw(animationTicks);
            }
            return;
        }
        fireball.fly();
        if (fireball.isOffScreen(screen)) {
            remove(slot);
            return;
        }
        // Drawn in flight this tick even if it is about to poof: the poof shows from the next one
        fireball.draw(animationTicks);
        if (fireball.isAbsorbedByTheWorld(gameEngine.getCollisionGrid())) {
            fireball.poof();
            fireball.getSoundPlayer().play(BLOCK);
        }
        final AxisAlignedBoundingBox searched = new AxisAlignedBoundingBox(
            fireball.testPointX() - OBJECT_SEARCH_WIDTH_PIXELS,
            fireball.testPointY() - OBJECT_SEARCH_HEIGHT_PIXELS,
            fireball.testPointX() + 1,
            fireball.testPointY() + 1
        );
        fireball.strikeObjects(gameEngine.getActiveObjectGrid().query(searched), screen);
        final LevelSceneContext levelSceneContext = gameEngine.getLevelSceneContext();
        if (levelSceneContext instanceof final HammerBroLevelScene hammerBroScene) {
            checkTreasureBoxHit(fireball, hammerBroScene);
        }
    }

    /** Frozen and still drawn: neither the fireballs nor the poofs move, and no throw is made. */
    @Override
    public void updateWhileHalted() {
        throwers.clear();
    }

    @Override
    public void reset() {
        removeAll();
    }

    public void removeAll() {
        throwers.clear();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            remove(slot);
        }
    }

    private int freeSlot() {
        for (int slot = SLOT_COUNT - 1; slot >= 0; slot--) {
            if (slots.get(slot) == null) {
                return slot;
            }
        }
        return -1;
    }

    private void remove(final int slot) {
        final PlayerFireball fireball = slots.get(slot);
        if (fireball != null) {
            fireball.detach();
            slots.set(slot, null);
        }
    }

    /**
     * Checks if the fireball hits any treasure boxes in a Hammer Bro battle. Treasure boxes are not in the active
     * object grid, so they need special handling.
     */
    private void checkTreasureBoxHit(
        final PlayerFireball fireball,
        final HammerBroLevelScene hammerBroScene
    ) {
        if (hammerBroScene.getBattle() == null) {
            return;
        }
        for (final TreasureBox box : hammerBroScene.getBattle().getBoxes()) {
            if (!box.isVisible()) {
                continue;
            }
            final int dx = fireball.testPointX() - (int) floor(box.getPosition().x());
            final int dy = fireball.testPointY() - (int) floor(box.getPosition().y());
            if (dx >= 0 && dx < TILE_SPRITE_SIZE && dy >= 0 && dy < TILE_SPRITE_SIZE) {
                fireball.poof();
                fireball.getSoundPlayer().play(BLOCK);
                break;
            }
        }
    }
}
