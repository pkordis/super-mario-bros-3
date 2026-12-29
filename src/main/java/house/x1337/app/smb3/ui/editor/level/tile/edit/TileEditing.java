package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.service.TileMoveSummary;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.TileReferenceReplacement;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Copy;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Link;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Unlink;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import lombok.RequiredArgsConstructor;

import java.awt.Component;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.Category.ENEMY;
import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static java.util.Comparator.comparing;

/**
 * Saves a tile edited in either tile window and brings everything that shows it up to date: the tile store, the
 * Tiles palettes and the open tabs of the tile's context, level scenes or world maps. A type whose layer in that
 * context differs from the old one also moves the tile to its new layer in every stored scene or map and every open
 * tab of that kind, after the author confirms. See {@code kb/editor.md}, "Editing tiles".
 *
 * <p>Linking a tile to the object of another tile merges it into that tile: once the author confirms, every stored
 * level scene and world map, and every open tab, gets the object's tile in its cells, and the linked tile leaves the
 * palette. See {@code kb/editor.md}, "Linking merges the tile".
 *
 * <p>Replacing gives a tile with a type the pixels of a new, unresolved one, which is then deleted. See
 * {@code kb/editor.md}, "Replacing an existing tile".
 *
 * <p>Replace With... puts one palette tile in place of another for good. See {@code kb/editor.md}, "Replace With".
 *
 * <p>Copy as New Type... makes another tile of the same pixels. See {@code kb/editor.md}, "Copy as New Type".
 */
@Singleton
@RequiredArgsConstructor
public class TileEditing {
    private final TileService tileService;
    private final LevelObjectService levelObjectService;
    private final LevelSceneService levelSceneService;
    private final LevelSceneTabs levelSceneTabs;
    private final TilePalettes tilePalettes;
    private final TileWindows tileWindows;
    private final WorldMapTabs worldMapTabs;
    private final WorldMapService worldMapService;
    private final TileReferenceReplacement tileReferenceReplacement;

    /**
     * Makes a new tile with the pixels of {@code source} and a type the author picks: any type of its context but the
     * ones a tile with these pixels already has. The copy joins the palette.
     *
     * @return the copy, empty when the author cancelled or no type is left
     */
    public Optional<Tile> copyAsNewType(
        final Component parent,
        final Tile source
    ) {
        final List<TileType> types = typesToCopyAs(source);
        if (types.isEmpty()) {
            tileWindows.sayNoTypeToCopyAs(parent, source);
            return Optional.empty();
        }
        final Optional<Tile> copy = tileWindows.chooseTypeToCopyAs(parent, source, types)
            .map(type -> tileService.copyAsType(source, type));
        copy.ifPresent(tilePalettes::showTile);
        return copy;
    }

    /** The types {@code source} can be copied as, by label. */
    List<TileType> typesToCopyAs(final Tile source) {
        final Set<TileType> taken = tileService.getTypesTakenBySamePixels(source);
        return TileType.getByExcludedCategory(VIRTUAL, ENEMY)
            .stream()
            .filter(type -> type.belongsTo(source.getContext()))
            .filter(type -> type != source.getType() && !taken.contains(type))
            .sorted(comparing(TileType::getLabel))
            .toList();
    }

    /**
     * @param parent  the window the confirmation is centred on
     * @param tile    the tile to change
     * @param changes what the form holds for it
     * @return {@code false} when the author cancelled the layer move, in which case nothing changed
     */
    public boolean save(final Component parent, final Tile tile, final TileChanges changes) {
        return save(parent, tile, changes, () -> { });
    }

    /**
     * As {@link #save(Component, Tile, TileChanges)}, storing {@code ownLevelObject}, the tile's own level object as
     * edited, once the layer move is confirmed; {@code null} stores none.
     */
    public boolean save(
        final Component parent,
        final Tile tile,
        final TileChanges changes,
        final LevelObjectRecord ownLevelObject
    ) {
        return save(parent, tile, changes, () -> {
            if (ownLevelObject != null) {
                levelObjectService.upsert(ownLevelObject);
            }
        });
    }

    /**
     * Links {@code tile} to a level object, to a new one made from a changed level object, or to none. A linked tile
     * takes the type of the level object's own tile and keeps its own description; linked to another tile's object,
     * it is merged into that tile.
     *
     * @param argbData the tile's pixels, {@code null} to keep its own
     * @return {@code false} when the author cancelled, in which case nothing changed
     */
    public boolean associate(
        final Component parent,
        final Tile tile,
        final int[] argbData,
        final LevelObjectAssociation association
    ) {
        return switch (association) {
            case Unlink _ -> save(parent, tile, new TileChanges(tile.getType(), tile.getDescription(), argbData));
            case Link link -> link(parent, tile, argbData, link.target().getId(), OBJECT_INTERACTIVE_SINGLE);
            case Copy copy -> confirmReplacement(parent, tile) && save(
                parent,
                tile,
                new TileChanges(linkedTileType(copy.source()), tile.getDescription(), argbData, tile.getId()),
                () -> levelObjectService.upsert(copy.toRecord(tile.getId()))
            );
        };
    }

    /**
     * Links a world map tile to a map object, or to none when {@code worldMapObject} is {@code null}. A linked tile
     * takes the type of the map object's own tile and keeps its own description; linked to another tile's object, it
     * is merged into that tile.
     *
     * @param argbData the tile's pixels, {@code null} to keep its own
     */
    public boolean associateWorldMapObject(
        final Component parent,
        final Tile tile,
        final int[] argbData,
        final WorldMapObjectRecord worldMapObject
    ) {
        if (worldMapObject == null) {
            return save(
                parent,
                tile,
                new TileChanges(
                    tile.getType(),
                    tile.getDescription(),
                    argbData
                )
            );
        }
        return link(parent, tile, argbData, worldMapObject.getId(), tile.getType());
    }

    /**
     * Gives {@code target}, a tile with a type, the pixels of the unresolved {@code source}, and deletes
     * {@code source}. The open tabs of their context show {@code target} where they held {@code source}.
     *
     * @param argbData the pixels {@code target} is drawn with from now on
     * @return {@code false} when the author cancelled, in which case nothing changed
     */
    public boolean replace(
        final Component parent,
        final Tile source,
        final Tile target,
        final int[] argbData
    ) {
        if (!tileWindows.confirmTileReplacement(parent, tileReplacementMessage(source, target))) {
            return false;
        }
        tileService.replacePixels(target, source, argbData);
        tilePalettes.showTile(target);
        if (target.getContext() == WORLD_MAP) {
            for (final WorldMapEditorTab tab : worldMapTabs.getWorldMapTabs()) {
                tab.replaceTile(source, target);
                if (tab.importsTile(target.getId())) {
                    tab.reRouteImportedLayers();
                }
            }
        } else {
            for (final LevelSceneEditorTab tab : levelSceneTabs.getLevelSceneTabs()) {
                tab.replaceTile(source, target);
                if (tab.importsTile(target.getId())) {
                    tab.reRouteImportedLayers();
                }
            }
        }
        return true;
    }

    /**
     * Puts {@code target} in place of {@code source} for good, once the author confirms: every stored level scene and
     * world map and every open tab get {@code target} in its cells, the tiles linked to {@code source} are linked to
     * {@code target}, {@code source} leaves the palette, and a later import of its pixels gets {@code target}.
     *
     * @return {@code false} when the two cannot replace each other or the author cancelled; nothing changed then
     */
    public boolean replaceWith(
        final Component parent,
        final Tile source,
        final Tile target
    ) {
        if (!canReplace(source, target)) {
            return false;
        }
        final int areas = tileReferenceReplacement.countAreas();
        if (!tileWindows.confirmReplaceWith(parent, replaceWithMessage(source, target, areas), source, target)) {
            return false;
        }
        tileService.markReplaced(source, target);
        mergeInto(parent, source, target, areas);
        tilePalettes.showTile(source);
        if (target.getContext() == WORLD_MAP) {
            worldMapTabs.getWorldMapTabs().stream()
                .filter(tab -> tab.importsTile(target.getId()))
                .forEach(WorldMapEditorTab::reRouteImportedLayers);
        } else {
            levelSceneTabs.getLevelSceneTabs().stream()
                .filter(tab -> tab.importsTile(target.getId()))
                .forEach(LevelSceneEditorTab::reRouteImportedLayers);
        }
        return true;
    }

    /** Two different tiles of one context, neither an enemy part, and no replacement leading back to the first. */
    boolean canReplace(
        final Tile source,
        final Tile target
    ) {
        return source.getId() != target.getId()
            && source.getContext() == target.getContext()
            && source.getType() != ENEMY_PART
            && target.getType() != ENEMY_PART
            && tileService.findReplacement(target).orElse(target).getId() != source.getId();
    }

    String replaceWithMessage(
        final Tile source,
        final Tile target,
        final int areas
    ) {
        return "<html>Tile " + nameOf(source) + " is replaced with tile " + nameOf(target) + " in the " + areas
            + " saved level scene(s) and world map(s) and in the open tabs.<br>"
            + "Tile #" + source.getId() + " leaves the palette for good, and a later import of its pixels gets tile #"
            + target.getId() + ".<br><br>"
            + "Replace it?</html>";
    }

    String referenceUpdateMessage(
        final Tile tile,
        final Tile target,
        final int areas
    ) {
        return "<html>Linking merges tile #" + tile.getId() + " into the object's tile #" + target.getId() + ":<br>"
            + "every reference to it is replaced, in the " + areas + " saved level scene(s) and world map(s) and in "
            + "the open tabs.<br>"
            + "The database is updated now, and tile #" + tile.getId() + " leaves the palette.<br><br>"
            + "Update all references?</html>";
    }

    String tileReplacementMessage(
        final Tile source,
        final Tile target
    ) {
        return "<html>Tile #" + target.getId() + " (" + target.getType().getLabel() + ") takes the pixels of the new "
            + "tile #" + source.getId() + ", everywhere it is used.<br>"
            + "Tile #" + source.getId() + " is deleted.<br><br>"
            + "Replace it?</html>";
    }

    String layerMoveMessage(
        final String from,
        final String to,
        final String storedKind,
        final TileMoveSummary stored,
        final int openCells
    ) {
        return "<html>The new type moves this tile from the <b>" + from + "</b> layer to the <b>" + to
            + "</b> layer:<br>"
            + stored.cells() + " cell(s) in " + stored.scenes() + " saved " + storedKind + "(s), and " + openCells
            + " cell(s) in the open tabs.<br>"
            + "A cell of the new layer that already holds a tile gets this one instead.<br><br>"
            + "Move it?</html>";
    }

    String replacementMessage(final long otherTiles) {
        return "<html>" + otherTiles + " other tile(s) are linked to this tile's level object.<br>"
            + "The new level object replaces that one for them too.<br><br>"
            + "Save it?</html>";
    }

    private boolean save(
        final Component parent,
        final Tile tile,
        final TileChanges changes,
        final Runnable onConfirmed
    ) {
        final boolean worldMapTile = tile.getContext() == WORLD_MAP;
        final LayerMove move = worldMapTile
            ? worldMapMove(tile, changes.type())
            : levelSceneMove(tile, changes.type());
        if (move != null && !confirmMove(parent, move)) {
            return false;
        }
        onConfirmed.run();
        changes.applyTo(tile);
        tileService.updateTile(tile);
        if (move != null) {
            move.apply().run();
        }
        tilePalettes.showTile(tile);
        if (worldMapTile) {
            refreshWorldMapTabs(tile);
        } else {
            refreshLevelSceneTabs(tile);
        }
        return true;
    }

    private void refreshLevelSceneTabs(final Tile tile) {
        for (final LevelSceneEditorTab tab : levelSceneTabs.getLevelSceneTabs()) {
            tab.refreshTile(tile);
            // Re-routing rebuilds a tab's layers from its import grid, so only the tabs whose import holds the tile
            if (tab.importsTile(tile.getId())) {
                tab.reRouteImportedLayers();
            }
        }
    }

    private void refreshWorldMapTabs(final Tile tile) {
        for (final WorldMapEditorTab tab : worldMapTabs.getWorldMapTabs()) {
            tab.refreshTile(tile);
            if (tab.importsTile(tile.getId())) {
                tab.reRouteImportedLayers();
            }
        }
    }

    /** The move a level scene tile's new type makes, or {@code null} when it stays on its layer or had none. */
    private LayerMove levelSceneMove(final Tile tile, final TileType newType) {
        final LevelSceneLayerType from = tile.getType() == null ? null : tile.getType().getLevelSceneLayerOwningType();
        final LevelSceneLayerType to = newType == null ? null : newType.getLevelSceneLayerOwningType();
        if (from == null || to == null || from == to) {
            return null;
        }
        final int tileId = tile.getId();
        return new LayerMove(
            from.getLabel(),
            to.getLabel(),
            "scene",
            levelSceneService.countTileCellsOutside(tileId, to),
            levelSceneTabs.getLevelSceneTabs().stream().mapToInt(tab -> tab.countTileCellsOutside(tileId, to)).sum(),
            () -> {
                levelSceneService.moveTile(tileId, to);
                levelSceneTabs.getLevelSceneTabs().forEach(tab -> tab.moveTile(tile, to));
            }
        );
    }

    /** The move a world map tile's new type makes, or {@code null} when it stays on its layer or had none. */
    private LayerMove worldMapMove(final Tile tile, final TileType newType) {
        final WorldMapLayerType from = tile.getType() == null ? null : tile.getType().getWorldMapLayerOwningType();
        final WorldMapLayerType to = newType == null ? null : newType.getWorldMapLayerOwningType();
        if (from == null || to == null || from == to) {
            return null;
        }
        final int tileId = tile.getId();
        return new LayerMove(
            from.getLabel(),
            to.getLabel(),
            "map",
            worldMapService.countTileCellsOutside(tileId, to),
            worldMapTabs.getWorldMapTabs().stream().mapToInt(tab -> tab.countTileCellsOutside(tileId, to)).sum(),
            () -> {
                worldMapService.moveTile(tileId, to);
                worldMapTabs.getWorldMapTabs().forEach(tab -> tab.moveTile(tile, to));
            }
        );
    }

    /**
     * Links {@code tile} to the object {@code objectId}, taking the type of the object's own tile, or
     * {@code fallbackType} when it has none. When that tile is another one, {@code tile} is merged into it.
     */
    private boolean link(
        final Component parent,
        final Tile tile,
        final int[] argbData,
        final int objectId,
        final TileType fallbackType
    ) {
        final Optional<Tile> objectTile = tileService.findById(objectId);
        final Optional<Tile> target = objectTile
            .filter(other -> other.getId() != tile.getId() && other.getContext() == tile.getContext());
        final TileChanges changes = new TileChanges(
            objectTile.map(Tile::getType).orElse(fallbackType),
            tile.getDescription(),
            argbData,
            objectId
        );
        if (target.isEmpty()) {
            return save(parent, tile, changes);
        }
        final int areas = tileReferenceReplacement.countAreas();
        if (!tileWindows.confirmReferenceUpdate(parent, referenceUpdateMessage(tile, target.get(), areas))
            || !save(parent, tile, changes)) {
            return false;
        }
        mergeInto(parent, tile, target.get(), areas);
        return true;
    }

    /** Replaces {@code tile} with {@code target} everywhere, and moves the tiles linked to it over to the target. */
    private void mergeInto(final Component parent, final Tile tile, final Tile target, final int areas) {
        tileWindows.showReferenceUpdate(
            parent,
            areas,
            progress -> tileReferenceReplacement.replace(tile.getId(), target.getId(), progress)
        );
        if (tile.getContext() == WORLD_MAP) {
            worldMapTabs.getWorldMapTabs().forEach(tab -> tab.replaceTile(tile, target));
        } else {
            levelSceneTabs.getLevelSceneTabs().forEach(tab -> tab.replaceTile(tile, target));
        }
        for (final Tile other : tileService.getTilesLinkedTo(tile.getId())) {
            if (other.getId() != tile.getId()) {
                other.setLevelObjectId(target.getId());
                tileService.updateTile(other);
                tilePalettes.showTile(other);
            }
        }
    }

    private String nameOf(final Tile tile) {
        final String description = tile.getDescription();
        return "#" + tile.getId() + (description == null || description.isBlank() ? "" : " (" + description + ")");
    }

    private TileType linkedTileType(final LevelObjectRecord levelObject) {
        return tileService.findById(levelObject.getId())
            .map(Tile::getType)
            .orElse(OBJECT_INTERACTIVE_SINGLE);
    }

    private boolean confirmReplacement(final Component parent, final Tile tile) {
        final long otherTiles = tileService.getTilesLinkedTo(tile.getId())
            .stream()
            .filter(other -> other.getId() != tile.getId())
            .count();
        return otherTiles == 0 || tileWindows.confirmLevelObjectReplacement(parent, replacementMessage(otherTiles));
    }

    private boolean confirmMove(final Component parent, final LayerMove move) {
        if (move.stored().cells() == 0 && move.openCells() == 0) {
            return true;
        }
        return tileWindows.confirmLayerMove(
            parent,
            layerMoveMessage(move.from(), move.to(), move.storedKind(), move.stored(), move.openCells())
        );
    }

    /**
     * A tile's move between the layers of one context: the layer labels, what the stored scenes or maps are called in
     * the confirmation, the cells it changes there and in the open tabs, and the move itself.
     */
    private record LayerMove(
        String from,
        String to,
        String storedKind,
        TileMoveSummary stored,
        int openCells,
        Runnable apply
    ) {
    }
}
