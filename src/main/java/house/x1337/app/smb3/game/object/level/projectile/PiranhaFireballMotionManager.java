package house.x1337.app.smb3.game.object.level.projectile;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/**
 * Owns the live piranha fireballs, in the four special-object slots a plant may use.
 */
@Singleton
@RequiredArgsConstructor
public final class PiranhaFireballMotionManager implements MotionManager {
    public static final int SLOT_COUNT = 4;

    private final ProjectileSlots<PiranhaFireball> slots = new ProjectileSlots<>(SLOT_COUNT);

    public boolean spawn(
        final GameEngine gameEngine,
        final PixelPosition topLeft,
        final FixedPointVelocity velocity
    ) {
        if (!slots.hasRoom()) {
            return false;
        }
        final PiranhaFireball fireball = getBean(PiranhaFireball.class, gameEngine);
        fireball.launch(topLeft, velocity);
        return slots.spawn(fireball);
    }

    /** @return the live fireballs, in slot order */
    public List<PiranhaFireball> getActiveFireballs() {
        return slots.getActive();
    }

    @Override
    public void update() {
        // The tick is in postCollision, after every enemy has had the chance to spit.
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

    public boolean isHitTestTick(final PiranhaFireball fireball) {
        return slots.isHitTestTick(fireball);
    }

    public int slotOf(final PiranhaFireball fireball) {
        return slots.slotOf(fireball);
    }
}
