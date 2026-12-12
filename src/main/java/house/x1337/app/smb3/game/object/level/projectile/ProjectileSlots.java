package house.x1337.app.smb3.game.object.level.projectile;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.PlayerVisibility.BACKGROUND;

/**
 * A fixed number of slots for projectiles, filled from the top, and the tick that runs them: off-screen removal,
 * motion, drawing, the player test and the catch, each of those two on alternate ticks by slot. See
 * kb/throwing-brothers.md, "Projectile slots".
 *
 * @param <P> the projectiles it holds
 */
public final class ProjectileSlots<P extends ThrownProjectile> {
    private final List<P> slots;
    @Getter
    private int frameCounter;

    public ProjectileSlots(final int count) {
        slots = new ArrayList<>(Collections.nCopies(count, null));
    }

    public boolean hasRoom() {
        return freeSlot().isPresent();
    }

    public boolean spawn(final P projectile) {
        final Optional<Integer> slot = freeSlot();
        if (slot.isEmpty()) {
            return false;
        }
        projectile.spawnIntoScene();
        slots.set(slot.get(), projectile);
        return true;
    }

    /** @return the live projectiles, in slot order */
    public List<P> getActive() {
        return slots.stream().filter(Objects::nonNull).toList();
    }

    /** @return the projectile's slot, or -1 if it holds none */
    public int slotOf(final P projectile) {
        for (int slot = 0; slot < slots.size(); slot++) {
            if (slots.get(slot) == projectile) {
                return slot;
            }
        }
        return -1;
    }

    public void tick() {
        frameCounter++;
        for (int slot = slots.size() - 1; slot >= 0; slot--) {
            final P projectile = slots.get(slot);
            if (projectile == null || removeIfOffScreen(slot)) {
                continue;
            }
            projectile.advance(frameCounter);
            if (projectile.isExpired()) {
                remove(slot);
                continue;
            }
            projectile.positionSprite();
            if (!projectile.isHeld() && isHitTestTick(slot) && hitsThePlayers(slot)) {
                continue;
            }
            if (!isHitTestTick(slot) && projectile.isCaughtBack()) {
                remove(slot);
            }
        }
    }

    /** Frozen, harmless and still drawn; the removal still runs, as it comes before the halt check. */
    public void tickWhileHalted() {
        frameCounter++;
        for (int slot = slots.size() - 1; slot >= 0; slot--) {
            if (slots.get(slot) != null) {
                removeIfOffScreen(slot);
            }
        }
    }

    public void removeAll() {
        for (int slot = 0; slot < slots.size(); slot++) {
            remove(slot);
        }
    }

    public boolean isHitTestTick(final P projectile) {
        final int slot = slotOf(projectile);
        return slot >= 0 && isHitTestTick(slot);
    }

    private boolean isHitTestTick(final int slot) {
        return ((slot + frameCounter) & 1) == 1;
    }

    private Optional<Integer> freeSlot() {
        for (int slot = slots.size() - 1; slot >= 0; slot--) {
            if (slots.get(slot) == null) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    /**
     * Hurts every foreground player the projectile touches, unless one of them puffs it.
     *
     * @return {@code true} if the projectile went up in a puff
     */
    private boolean hitsThePlayers(final int slot) {
        final P projectile = slots.get(slot);
        final List<LevelScenePlayer> touched = projectile.getGameEngine().getAllPlayers().stream()
            .filter(LevelScenePlayer.class::isInstance)
            .map(LevelScenePlayer.class::cast)
            .filter(player -> player.getVisibility() != BACKGROUND)
            .filter(projectile::overlaps)
            .toList();
        for (final LevelScenePlayer player : touched) {
            if (projectile.isPuffedBy(player)) {
                projectile.puff();
                remove(slot);
                return true;
            }
            player.getHurtBy(projectile);
        }
        return false;
    }

    private boolean removeIfOffScreen(final int slot) {
        final P projectile = slots.get(slot);
        final AxisAlignedBoundingBox screen = projectile.getGameEngine().getCameraState().getActiveObjectRegion(0);
        if (!projectile.isOffScreen(screen)) {
            return false;
        }
        remove(slot);
        return true;
    }

    private void remove(final int slot) {
        final P projectile = slots.get(slot);
        if (projectile == null) {
            return;
        }
        projectile.setExpired(true);
        projectile.detach();
        slots.set(slot, null);
    }
}
