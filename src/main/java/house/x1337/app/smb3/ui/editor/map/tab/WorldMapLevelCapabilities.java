package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.map.level.WorldMapLevelEditing;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.game.map.LevelNumberOverlay.HIGHEST_NUMBER;
import static house.x1337.app.smb3.game.map.LevelNumberOverlay.LOWEST_NUMBER;

/**
 * The Levels of a world map: on level tiles of Paths and Levels or on NPCs, their numbering rules, and the
 * confirmation that deletes a Level when what holds it goes. See kb/world-map-editor.md, "Levels".
 */
public interface WorldMapLevelCapabilities extends WorldMapNpcCapabilities {
    List<Level> getLevels();
    Map<String, String> getLevelSceneTitles();
    Set<Coordinates> getCellsKeptThisGesture();

    /** Adds {@code level}, or replaces the Level with its id. */
    default void putLevel(final Level level) {
        getLevels().removeIf(existing -> existing.getId().equals(level.getId()));
        getLevels().add(level);
        getGrid().repaint();
    }

    default void dropLevel(final Level level) {
        getLevels().removeIf(existing -> existing.getId().equals(level.getId()));
        getGrid().repaint();
    }

    default Optional<Level> findLevel(final LevelAnchor anchor, final Coordinates cell) {
        return getLevels().stream().filter(level -> level.isAt(anchor, cell)).findFirst();
    }

    default Optional<Level> findLevelAt(final LevelSpot spot) {
        return findLevel(spot.anchor(), spot.cell());
    }

    /**
     * The place under the pointer that can hold a Level on the active layer: a level tile on Paths and Levels, or the
     * NPC under {@code levelPixel} on Active Map Objects. Empty on a hidden layer or anywhere else.
     */
    default Optional<LevelSpot> findLevelSpotAt(final Coordinates cell, final Coordinates levelPixel) {
        if (isOutsideTheMap(cell) || !getActiveLayer().isVisible()) {
            return Optional.empty();
        }
        if (getActiveLayerType() == PATHS_AND_LEVELS) {
            return levelTileTypeAt(cell)
                .map(type -> new LevelSpot(TILE, cell, type.isNumberedLevelTile(), type == MAP_TOAD_HOUSE));
        }
        if (getActiveLayerType() == ACTIVE_MAP_OBJECTS) {
            return findEnemyAt(levelPixel).map(enemy -> new LevelSpot(NPC, enemy.rendererCell(), false));
        }
        return Optional.empty();
    }

    default boolean hasAnchor(final Level level) {
        if (isOutsideTheMap(level.getCell())) {
            return false;
        }
        if (level.getAnchor() == TILE) {
            return levelTileTypeAt(level.getCell()).isPresent();
        }
        return findEnemyPlacements().stream().anyMatch(enemy -> enemy.rendererCell().equals(level.getCell()));
    }

    /** What keeps {@code level} from being saved on {@code spot}, or empty when nothing does. */
    default Optional<String> findLevelProblem(
        final Level level,
        final LevelSpot spot
    ) {
        if (level.getLevelSceneId() == null) {
            return Optional.of("Choose the level scene the Level starts.");
        }
        if (!spot.numbered()) {
            return level.getNumber() == 0 ? Optional.empty() : Optional.of("Only a numbered level tile has a number.");
        }
        if (level.getNumber() < LOWEST_NUMBER || level.getNumber() > HIGHEST_NUMBER) {
            return Optional.of("The number must be between " + LOWEST_NUMBER + " and " + HIGHEST_NUMBER + ".");
        }
        final boolean taken = getLevels().stream()
            .anyMatch(other -> other.getNumber() == level.getNumber() && !other.getId().equals(level.getId()));
        return taken ? Optional.of("Number " + level.getNumber() + " is already used on this map.") : Optional.empty();
    }

    default int nextFreeNumber() {
        for (int number = LOWEST_NUMBER; number <= HIGHEST_NUMBER; number++) {
            final int candidate = number;
            if (getLevels().stream().noneMatch(level -> level.getNumber() == candidate)) {
                return candidate;
            }
        }
        return LOWEST_NUMBER;
    }

    /** Starts a press or drag: a Level kept by a declined erase is not asked about again until the next press. */
    default void beginGesture() {
        getCellsKeptThisGesture().clear();
    }

    /**
     * Whether what holds a Level on {@code cell} may go: yes when there is no Level, or once the Level is deleted
     * after the user confirms. A declined cell is not asked about again during the same gesture.
     */
    default boolean releaseLevel(
        final LevelAnchor anchor,
        final Coordinates cell
    ) {
        final Optional<Level> level = findLevel(anchor, cell);
        if (level.isEmpty()) {
            return true;
        }
        if (getCellsKeptThisGesture().contains(cell)
            || !levelEditing().confirmAndDelete(this, List.of(level.get()))) {
            getCellsKeptThisGesture().add(cell);
            return false;
        }
        dropLevel(level.get());
        return true;
    }

    @Override
    default boolean nudgeSelectedEnemy(
        final int columns,
        final int rows
    ) {
        final EnemyPlacement selected = getSelectedEnemyPlacement();
        final Optional<Level> level = selected == null ? Optional.empty() : findLevel(NPC, selected.rendererCell());
        if (!WorldMapNpcCapabilities.super.nudgeSelectedEnemy(columns, rows)) {
            return false;
        }
        level.ifPresent(moved -> moved.setCell(getSelectedEnemyPlacement().rendererCell()));
        if (selected != null) {
            moveLock(selected.rendererCell(), getSelectedEnemyPlacement().rendererCell());
        }
        return true;
    }

    /** @return the cell of the lock NPC under {@code levelPixel}, while the NPC layer is active */
    default Optional<Coordinates> findLockAt(final Coordinates levelPixel) {
        if (!isNpcLayerActive()) {
            return Optional.empty();
        }
        return findEnemyAt(levelPixel)
            .filter(placement -> findStampOf(placement)
                .filter(stamp -> stamp.getEnemyType() != null && stamp.getEnemyType().isMapLock())
                .isPresent())
            .map(EnemyPlacement::rendererCell);
    }

    /**
     * @return the tab's Levels among {@code fortressIds} that open no lock other than the one on {@code lockCell}
     */
    default List<Level> findFortressesFreeFor(
        final Coordinates lockCell,
        final Collection<String> fortressIds
    ) {
        return getLevels().stream()
            .filter(level -> fortressIds.contains(level.getId()))
            .filter(level -> level.getLockCell() == null || level.getLockCell().equals(lockCell))
            .toList();
    }

    default Optional<Level> findFortressOpening(final Coordinates lockCell) {
        return getLevels().stream().filter(level -> lockCell.equals(level.getLockCell())).findFirst();
    }

    /** Makes {@code fortress} the one Level opening the lock on {@code lockCell}, or none when it is empty. */
    default void openLockWith(
        final Coordinates lockCell,
        final Level fortress
    ) {
        getLevels().stream()
            .filter(level -> lockCell.equals(level.getLockCell()))
            .forEach(level -> level.setLockCell(null));
        if (fortress != null) {
            fortress.setLockCell(lockCell);
        }
        getGrid().repaint();
    }

    /** A lock that moves keeps the fortress that opens it; one that goes, with {@code to} {@code null}, loses it. */
    default void moveLock(
        final Coordinates from,
        final Coordinates to
    ) {
        getLevels().stream()
            .filter(level -> from.equals(level.getLockCell()))
            .forEach(level -> level.setLockCell(to));
    }

    /** The Levels on {@code cell}, the tile's first, as the status bar shows them. */
    default String levelNote(final Coordinates cell) {
        final StringBuilder note = new StringBuilder();
        for (final LevelAnchor anchor : List.of(TILE, NPC)) {
            findLevel(anchor, cell).ifPresent(level -> note.append("  |  ").append(describeLevel(level)));
        }
        return note.toString();
    }

    default String describeLevel(final Level level) {
        final String title = getLevelSceneTitles().get(level.getLevelSceneId());
        final String name = level.getNumber() == 0 ? "Level" : "Level " + level.getNumber();
        return name + ": " + (title == null ? "(missing scene)" : title);
    }

    default WorldMapLevelEditing levelEditing() {
        return getBean(WorldMapLevelEditing.class);
    }

    private Optional<TileType> levelTileTypeAt(final Coordinates cell) {
        final Tile tile = getLayer(PATHS_AND_LEVELS).getTiles()[cell.y()][cell.x()];
        return tile == null || tile.getType() == null || !tile.getType().isLevelTile()
            ? Optional.empty()
            : Optional.of(tile.getType());
    }
}
