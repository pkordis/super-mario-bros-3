package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.service.EnemyStampService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The enemies placed on the NPC layer of an editor tab, a level scene's or a world map's: placing, selecting, nudging
 * and removing them, each by its pixel box. See kb/editor.md, "Enemy placements".
 */
public interface EnemyPlacementCapabilities {
    EnemyPlacement getSelectedEnemyPlacement();
    EnemyPlacementGrid getEnemyPlacementGrid();
    EnemyStampService getEnemyStampService();
    boolean isNpcLayerActive();
    void setSelectedEnemyPlacement(EnemyPlacement placement);

    /** The NPC layer's placements, bottom to top; changing the list changes the tab's content. */
    List<EnemyPlacement> findEnemyPlacements();

    /** Whether the placement's rendering starter falls outside the tab's grid. */
    boolean isOffTheGrid(EnemyPlacement placement);

    /** Whether the stamp's own rules let it go where {@code placement} puts it. */
    default boolean allowsApplication(final EnemyStamp enemy, final EnemyPlacement placement) {
        return true;
    }

    default Optional<EnemyStamp> findStampOf(final EnemyPlacement placement) {
        return getEnemyStampService().findById(placement.stampId()).filter(EnemyStamp::isWellFormed);
    }

    default Optional<PixelArea> boundsOf(final EnemyPlacement placement) {
        return findStampOf(placement).map(stamp -> stamp.boundsOf(placement));
    }

    /** The pixel boxes of the enemies, other than {@code ignored}, whose box reaches into {@code area}. */
    default List<PixelArea> enemiesOverlapping(final PixelArea area, final EnemyPlacement ignored) {
        return findEnemyPlacements()
            .stream()
            .filter(placement -> !placement.equals(ignored))
            .map(this::boundsOf)
            .flatMap(Optional::stream)
            .filter(bounds -> bounds.intersects(area))
            .toList();
    }

    /** Refuses a placement over {@code area} that overlaps an enemy other than {@code ignored}, which then blinks. */
    default boolean refusesOverlap(final PixelArea area, final EnemyPlacement ignored) {
        final List<PixelArea> blockers = enemiesOverlapping(area, ignored);
        if (blockers.isEmpty()) {
            return false;
        }
        getEnemyPlacementGrid().refusePlacement(blockers);
        return true;
    }

    /** The topmost enemy whose box holds {@code levelPixel}. */
    default Optional<EnemyPlacement> findEnemyAt(final Coordinates levelPixel) {
        final List<EnemyPlacement> placements = findEnemyPlacements();
        for (int index = placements.size() - 1; index >= 0; index--) {
            final EnemyPlacement placement = placements.get(index);
            if (boundsOf(placement).filter(bounds -> bounds.contains(levelPixel)).isPresent()) {
                return Optional.of(placement);
            }
        }
        return Optional.empty();
    }

    /** Selects the enemy under {@code levelPixel} on the active NPC layer, or nothing. */
    default void selectEnemyAt(final Coordinates levelPixel) {
        final EnemyPlacement selected = isNpcLayerActive() ? findEnemyAt(levelPixel).orElse(null) : null;
        if (!Objects.equals(selected, getSelectedEnemyPlacement())) {
            setSelectedEnemyPlacement(selected);
            getEnemyPlacementGrid().repaint();
        }
    }

    default boolean removeEnemyAt(final Coordinates levelPixel) {
        if (!isNpcLayerActive()) {
            return false;
        }
        final Optional<EnemyPlacement> enemy = findEnemyAt(levelPixel);
        enemy.ifPresent(placement -> {
            findEnemyPlacements().remove(placement);
            if (placement.equals(getSelectedEnemyPlacement())) {
                setSelectedEnemyPlacement(null);
            }
        });
        return enemy.isPresent();
    }

    default void stampEnemy(final EnemyStamp enemy, final Coordinates cell) {
        placeEnemy(enemy, enemy.placedAt(cell));
    }

    /**
     * Places a whole enemy on the NPC layer at {@code placement}'s pixel, and selects it. Refuses a placement whose
     * rendering starter is off the grid, and to place anywhere but the active NPC layer. A placement the stamp's own
     * rules refuse has its box blink, and one over another enemy has that enemy blink.
     */
    default void placeEnemy(final EnemyStamp enemy, final EnemyPlacement placement) {
        if (!isNpcLayerActive() || !enemy.isWellFormed() || isOffTheGrid(placement)) {
            return;
        }
        final PixelArea bounds = enemy.boundsOf(placement);
        if (refusesApplication(enemy, placement, bounds) || refusesOverlap(bounds, null)) {
            return;
        }
        findEnemyPlacements().add(placement);
        setSelectedEnemyPlacement(placement);
        getEnemyPlacementGrid().notePlacement(bounds);
        getEnemyPlacementGrid().repaint();
    }

    /**
     * Moves the selected enemy by ({@code dx}, {@code dy}) level pixels. Refused when its rendering starter would
     * leave the grid, when the stamp's rules refuse the new place, or when its box would overlap another enemy.
     *
     * @return whether it moved
     */
    default boolean nudgeSelectedEnemy(final int dx, final int dy) {
        final EnemyPlacement selected = getSelectedEnemyPlacement();
        final List<EnemyPlacement> placements = findEnemyPlacements();
        final int index = selected == null ? -1 : placements.indexOf(selected);
        if (!isNpcLayerActive() || index < 0) {
            return false;
        }
        final EnemyPlacement moved = selected.movedBy(dx, dy);
        final Optional<EnemyStamp> stamp = findStampOf(moved);
        if (stamp.isEmpty() || isOffTheGrid(moved)) {
            return false;
        }
        final PixelArea bounds = stamp.get().boundsOf(moved);
        if (refusesApplication(stamp.get(), moved, bounds) || refusesOverlap(bounds, selected)) {
            return false;
        }
        placements.set(index, moved);
        setSelectedEnemyPlacement(moved);
        getEnemyPlacementGrid().repaint();
        return true;
    }

    private boolean refusesApplication(
        final EnemyStamp enemy,
        final EnemyPlacement placement,
        final PixelArea bounds
    ) {
        if (allowsApplication(enemy, placement)) {
            return false;
        }
        getEnemyPlacementGrid().refusePlacement(List.of(bounds));
        return true;
    }

    default String enemyPlacementNote(final Coordinates enemyPixel) {
        return enemyPixel == null
            ? "  |  click places its rendering starter"
            : "  |  click places its rendering starter at x=" + enemyPixel.x() + " y=" + enemyPixel.y()
            + " (Ctrl: on the cell)";
    }

    /** The selected enemy's position in level pixels, and how to nudge it; empty while none is selected. */
    default String selectedEnemyNote() {
        final EnemyPlacement selectedEnemyPlacement = getSelectedEnemyPlacement();
        return selectedEnemyPlacement == null
            ? ""
            : "  |  selected enemy at x=" + selectedEnemyPlacement.x() + " y=" + selectedEnemyPlacement.y()
            + " (arrows: 1 px, Shift: 4 px)";
    }
}
