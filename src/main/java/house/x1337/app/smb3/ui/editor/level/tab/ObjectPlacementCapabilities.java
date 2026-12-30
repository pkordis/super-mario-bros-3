package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.ObjectStampService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.TileType.CABLE;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.WOODEN_PLATFORM_BEHAVIOUR;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floorDiv;

/**
 * The objects placed in a level scene's NPC layer, always on the tile grid, and the behaviours given to its wooden
 * platforms. An object blocks other objects and enemies with its whole box, and a cable-bound wooden platform goes only
 * over a cable. See kb/editor.md, "Object placements".
 */
public interface ObjectPlacementCapabilities extends EnemyStampCapabilities {
    ObjectStampService getObjectStampService();
    ObjectPlacement getSelectedObjectPlacement();
    void setSelectedObjectPlacement(ObjectPlacement placement);

    /** Asks the author how a wooden platform moves, {@code current} being what it does now; empty when cancelled. */
    Optional<WoodenPlatformBehaviour> askPlatformBehaviour(WoodenPlatformBehaviour current);

    /** The NPC layer's object placements, bottom to top; changing the list changes the tab's content. */
    default List<ObjectPlacement> findObjectPlacements() {
        final List<LevelSceneLayer> layers = getLayers();
        if (layers == null) {
            return List.of();
        }
        return layers.stream()
            .filter(layer -> layer.getType() == NON_PLAYABLE_CHARACTERS && layer.getObjectPlacements() != null)
            .findFirst()
            .map(LevelSceneLayer::getObjectPlacements)
            .orElse(List.of());
    }

    default Optional<ObjectStamp> findObjectStampOf(final ObjectPlacement placement) {
        return getObjectStampService().findById(placement.stampId()).filter(ObjectStamp::isWellFormed);
    }

    default Optional<MultiTileArea> cellsOf(final ObjectPlacement placement) {
        return findObjectStampOf(placement).map(stamp -> stamp.cellsOf(placement));
    }

    default Optional<PixelArea> objectBoundsOf(final ObjectPlacement placement) {
        return cellsOf(placement).map(MultiTileArea::toPixelArea);
    }

    @Override
    default List<PixelArea> placedObjectsOverlapping(final PixelArea area, final ObjectPlacement ignored) {
        return findObjectPlacements()
            .stream()
            .filter(placement -> !placement.equals(ignored))
            .map(this::objectBoundsOf)
            .flatMap(Optional::stream)
            .filter(bounds -> bounds.intersects(area))
            .toList();
    }

    /** The topmost object whose box holds {@code levelPixel}. */
    default Optional<ObjectPlacement> findObjectAt(final Coordinates levelPixel) {
        final Coordinates cell = of(
            floorDiv(levelPixel.x(), TILE_SPRITE_SIZE),
            floorDiv(levelPixel.y(), TILE_SPRITE_SIZE)
        );
        final List<ObjectPlacement> placements = findObjectPlacements();
        for (int index = placements.size() - 1; index >= 0; index--) {
            final ObjectPlacement placement = placements.get(index);
            if (cellsOf(placement).filter(cells -> cells.contains(cell)).isPresent()) {
                return Optional.of(placement);
            }
        }
        return Optional.empty();
    }

    /** Selects the object under {@code levelPixel} on the active NPC layer, or none when it is {@code null}. */
    default void selectObjectAt(final Coordinates levelPixel) {
        final ObjectPlacement selected = isNpcLayerActive() && levelPixel != null
            ? findObjectAt(levelPixel).orElse(null)
            : null;
        if (!Objects.equals(selected, getSelectedObjectPlacement())) {
            setSelectedObjectPlacement(selected);
            getLevelSceneEditorGrid().repaint();
        }
    }

    /** Removes the topmost object under {@code levelPixel}, and with it its behaviour. */
    default boolean removeObjectAt(final Coordinates levelPixel) {
        if (!isNpcLayerActive()) {
            return false;
        }
        final Optional<ObjectPlacement> object = findObjectAt(levelPixel);
        object.ifPresent(placement -> {
            findObjectPlacements().remove(placement);
            if (placement.equals(getSelectedObjectPlacement())) {
                setSelectedObjectPlacement(null);
            }
        });
        return object.isPresent();
    }

    /**
     * Places the stamp with its rendering starter part on {@code cell}, and selects it. Refused off the active NPC
     * layer, when its box would leave the scene, and when that box overlaps an enemy or another object, which blink.
     * A cable-bound wooden platform off a cable is refused too, and its box blinks.
     */
    default void placeObject(final ObjectStamp stamp, final Coordinates cell) {
        if (!isNpcLayerActive() || !stamp.isWellFormed()) {
            return;
        }
        final ObjectPlacement placement = stamp.placedAt(cell);
        final MultiTileArea cells = stamp.cellsOf(placement);
        if (isOutsideTheScene(cells) || refusesObjectOverlap(cells.toPixelArea(), null)) {
            return;
        }
        if (stamp.isCableBoundWoodenPlatform() && !isOverACable(cells)) {
            getLevelSceneEditorGrid().refusePlacement(List.of(cells.toPixelArea()));
            return;
        }
        findObjectPlacements().add(placement);
        setSelectedObjectPlacement(placement);
        getLevelSceneEditorGrid().notePlacement(cells.toPixelArea());
        getLevelSceneEditorGrid().repaint();
    }

    /**
     * Moves the selected object by whole cells. A moved object loses its behaviour. Refused when its box would leave
     * the scene or overlap an enemy or another object, and when a cable-bound wooden platform would leave its cable.
     *
     * @return whether it moved
     */
    default boolean nudgeSelectedObject(final int columns, final int rows) {
        final ObjectPlacement selected = getSelectedObjectPlacement();
        final List<ObjectPlacement> placements = findObjectPlacements();
        final int index = selected == null ? -1 : placements.indexOf(selected);
        if (!isNpcLayerActive() || index < 0) {
            return false;
        }
        final ObjectPlacement moved = selected.movedBy(columns, rows).withBehaviour(null);
        final Optional<MultiTileArea> cells = cellsOf(moved);
        if (cells.isEmpty()
            || isOutsideTheScene(cells.get())
            || refusesObjectOverlap(cells.get().toPixelArea(), selected)
            || isCableBoundOffACable(moved, cells.get())) {
            return false;
        }
        placements.set(index, moved);
        setSelectedObjectPlacement(moved);
        getLevelSceneEditorGrid().repaint();
        return true;
    }

    /** The selected object's cell and behaviour, and how to move it; empty while none is selected. */
    default String selectedObjectNote() {
        final ObjectPlacement selected = getSelectedObjectPlacement();
        if (selected == null) {
            return "";
        }
        final String behaviour = selected.behaviour() == null ? "none" : selected.behaviour().getLabel();
        return "  |  selected object at col=" + selected.column() + " row=" + selected.row()
            + ", behaviour: " + behaviour + " (arrows: 1 cell)";
    }

    /**
     * Whether a cable-bound wooden platform over {@code cells} has a cable tile, on the land decorations layer, under
     * one of its middle cells: either of its two middle columns, in either of its rows.
     */
    default boolean isOverACable(final MultiTileArea cells) {
        final Tile[][] tiles = getLayers() == null ? null : getLayers()
            .stream()
            .filter(layer -> layer.getType() == DECORATIONS_LAND)
            .findFirst()
            .map(LevelSceneLayer::getTiles)
            .orElse(null);
        if (tiles == null) {
            return false;
        }
        final int leftMiddleColumn = cells.column() + cells.columns() / 2 - 1;
        for (int row = cells.row(); row <= cells.lastRow(); row++) {
            for (int column = leftMiddleColumn; column <= leftMiddleColumn + 1; column++) {
                if (row >= 0 && row < tiles.length && column >= 0 && column < tiles[row].length
                    && tiles[row][column] != null && tiles[row][column].getType() == CABLE) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isCableBoundOffACable(
        final ObjectPlacement placement,
        final MultiTileArea cells
    ) {
        return findObjectStampOf(placement).filter(ObjectStamp::isCableBoundWoodenPlatform).isPresent()
            && !isOverACable(cells);
    }

    default boolean isOutsideTheScene(final MultiTileArea cells) {
        final LevelSceneDimensions dimensions = getLevelSceneDimensions();
        return cells.column() < 0 || cells.row() < 0
            || cells.lastColumn() >= dimensions.columns()
            || cells.lastRow() >= dimensions.rows();
    }

    /** The cells a platform behaviour placed with its lower-left cell on {@code cell} covers. */
    default MultiTileArea platformBehaviourCellsAt(final Coordinates cell) {
        return new MultiTileArea(
            cell.x(),
            cell.y() - WOODEN_PLATFORM_BEHAVIOUR.getRows() + 1,
            WOODEN_PLATFORM_BEHAVIOUR.getColumns(),
            WOODEN_PLATFORM_BEHAVIOUR.getRows()
        );
    }

    /** The wooden platform whose box is exactly {@code cells}. */
    default Optional<ObjectPlacement> findPlatformCovering(final MultiTileArea cells) {
        return findObjectPlacements()
            .stream()
            .filter(placement -> findObjectStampOf(placement)
                .filter(ObjectStamp::isFreeFallingWoodenPlatform)
                .map(stamp -> stamp.cellsOf(placement).equals(cells))
                .orElse(false))
            .findFirst();
    }

    /**
     * Gives the wooden platform exactly under a platform behaviour placed on {@code cell} the behaviour the author
     * picks; giving it again replaces it. With no such platform nothing is placed and the behaviour's box blinks.
     */
    default void placePlatformBehaviour(final Coordinates cell) {
        if (!isNpcLayerActive()) {
            return;
        }
        final MultiTileArea cells = platformBehaviourCellsAt(cell);
        final Optional<ObjectPlacement> platform = findPlatformCovering(cells);
        if (platform.isEmpty()) {
            getLevelSceneEditorGrid().refusePlacement(List.of(cells.toPixelArea()));
            return;
        }
        final Optional<WoodenPlatformBehaviour> behaviour = askPlatformBehaviour(platform.get().behaviour());
        if (behaviour.isEmpty()) {
            return;
        }
        final List<ObjectPlacement> placements = findObjectPlacements();
        final ObjectPlacement updated = platform.get().withBehaviour(behaviour.get());
        placements.set(placements.indexOf(platform.get()), updated);
        if (platform.get().equals(getSelectedObjectPlacement())) {
            setSelectedObjectPlacement(updated);
        }
        getLevelSceneEditorGrid().repaint();
    }

    /** Takes the behaviour off the platform that has one and covers {@code cell}; the platform stays. */
    default boolean removePlatformBehaviourAt(final Coordinates cell) {
        if (!isNpcLayerActive()) {
            return false;
        }
        final List<ObjectPlacement> placements = findObjectPlacements();
        for (int index = placements.size() - 1; index >= 0; index--) {
            final ObjectPlacement placement = placements.get(index);
            if (placement.behaviour() != null
                && cellsOf(placement).filter(cells -> cells.contains(cell)).isPresent()) {
                final ObjectPlacement updated = placement.withBehaviour(null);
                placements.set(index, updated);
                if (placement.equals(getSelectedObjectPlacement())) {
                    setSelectedObjectPlacement(updated);
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Puts the stamp made from {@code tile} in place of the tile: every cell of every layer holding it is emptied and
     * the stamp placed on the NPC layer at it, unless it is there already. The import grid keeps the tile, which a
     * later re-route places as the stamp too.
     */
    default void replaceTileWithItsStamp(final Tile tile) {
        final List<EnemyPlacement> enemies = findEnemyPlacements();
        final List<ObjectPlacement> objects = findObjectPlacements();
        for (final LevelSceneLayer layer : getLayers()) {
            final Tile[][] tiles = layer.getTiles();
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    if (tiles[row][column] == null || tiles[row][column].getId() != tile.getId()) {
                        continue;
                    }
                    tiles[row][column] = NULL_TILE;
                    if (tile.getReplacedByEnemyStampId() != null) {
                        final EnemyPlacement enemy = new EnemyPlacement(
                            tile.getReplacedByEnemyStampId(), column * TILE_SPRITE_SIZE, row * TILE_SPRITE_SIZE);
                        if (!enemies.contains(enemy)) {
                            enemies.add(enemy);
                        }
                    } else {
                        final ObjectPlacement object = new ObjectPlacement(
                            tile.getReplacedByObjectStampId(), column, row, null);
                        if (!objects.contains(object)) {
                            objects.add(object);
                        }
                    }
                }
            }
        }
        getLevelSceneEditorGrid().repaint();
    }
}
