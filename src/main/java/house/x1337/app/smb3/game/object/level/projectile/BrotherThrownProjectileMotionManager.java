package house.x1337.app.smb3.game.object.level.projectile;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.MotionManager;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * Owns the projectiles the brothers throw, in the six slots they share. It ticks them after every enemy has moved, so
 * one held in a hand follows the hand of the same tick.
 */
@Singleton
@RequiredArgsConstructor
public final class BrotherThrownProjectileMotionManager implements MotionManager {
    public static final int SLOT_COUNT = 6;

    private final ProjectileSlots<ThrownProjectile> slots = new ProjectileSlots<>(SLOT_COUNT);

    public boolean hasRoom() {
        return slots.hasRoom();
    }

    public boolean spawn(final ThrownProjectile projectile) {
        return slots.spawn(projectile);
    }

    public List<ThrownProjectile> getActiveProjectiles() {
        return slots.getActive();
    }

    @Override
    public void update() {
        // The tick is in postCollision, after every brother has had the chance to throw.
    }

    @Override
    public void postCollision() {
        slots.tick();
    }

    @Override
    public void updateWhileHalted() {
        slots.tickWhileHalted();
    }

    @Override
    public void reset() {
        removeAll();
    }

    public void removeAll() {
        slots.removeAll();
    }
}
