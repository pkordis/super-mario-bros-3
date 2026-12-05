package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import lombok.Getter;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BRIDGE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LOCK_GATE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;

/**
 * One run of a world map in the tester: the map, its Levels and NPCs, where the player walks, the Levels cleared so
 * far and the player's power-up between levels. None of it is stored. See kb/world-map-runtime.md.
 */
@Getter
@Prototype
public final class WorldMapRun implements WorldMapGround {
    private final WorldMap worldMap;
    private final List<Level> levels;
    private final List<WorldMapNpc> nonPlayableCharacters;
    private final WorldMapWalk walk;
    private final Set<String> clearedLevelIds = new HashSet<>();
    private PlayerMode mode = SHRUNK;
    private Level enteredLevel;

    public WorldMapRun(
        final WorldMapEditorTab tab,
        final List<WorldMapNpc> nonPlayableCharacters
    ) {
        this.worldMap = tab.toWorldMap();
        this.levels = List.copyOf(tab.getLevels());
        this.nonPlayableCharacters = List.copyOf(nonPlayableCharacters);
        this.walk = new WorldMapWalk(tab.findStartTileCells().getFirst().toTileSpriteSize());
    }

    @Override
    public boolean isOnTheMap(final Coordinates cell) {
        final WorldMapDimensions dimensions = worldMap.getDimensions();
        return cell.x() >= 0 && cell.y() >= 0 && cell.x() < dimensions.columns() && cell.y() < dimensions.rows();
    }

    @Override
    public boolean isWalkable(final Coordinates cell) {
        return isOnTheMap(cell)
            && typeAt(PATHS_AND_LEVELS, cell).filter(type -> type == MAP_PATH || type == MAP_BRIDGE).isPresent()
            && typeAt(ACTIVE_MAP_OBJECTS, cell).filter(type -> type == MAP_LOCK_GATE).isEmpty();
    }

    @Override
    public boolean blocksPassage(final Coordinates cell) {
        return findLevelAt(cell).filter(level -> !clearedLevelIds.contains(level.getId())).isPresent();
    }

    /**
     * The Level the player enters on {@code cell}: an NPC's before a level tile's. A Level whose NPC or level tile is
     * gone, or that has no level scene, is not there.
     */
    public Optional<Level> findLevelAt(final Coordinates cell) {
        return levels.stream()
            .filter(level -> level.getCell().equals(cell) && level.getLevelSceneId() != null && sitsOnItsAnchor(level))
            .min(Comparator.comparing(level -> level.getAnchor() == NPC ? 0 : 1));
    }

    public void enter(final Level level) {
        enteredLevel = level;
    }

    public boolean isInLevel() {
        return enteredLevel != null;
    }

    /**
     * Back on the map, on the cell of the Level left: a cleared Level lets the player pass, and the power-up the
     * player finished with is kept. A player who died comes back small.
     */
    public void returnFromLevel(final boolean cleared, final PlayerMode modeAtTheEnd) {
        if (enteredLevel == null) {
            return;
        }
        if (cleared) {
            clearedLevelIds.add(enteredLevel.getId());
        }
        mode = cleared ? modeAtTheEnd : SHRUNK;
        enteredLevel = null;
        walk.stand();
    }

    private boolean sitsOnItsAnchor(final Level level) {
        final LevelAnchor anchor = level.getAnchor();
        if (anchor == NPC) {
            return nonPlayableCharacters.stream().anyMatch(npc -> npc.cell().equals(level.getCell()));
        }
        return isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(TileType::isLevelTile).isPresent();
    }

    private Optional<TileType> typeAt(final WorldMapLayerType layerType, final Coordinates cell) {
        final Tile tile = worldMap.getLayer(layerType).getTiles()[cell.y()][cell.x()];
        return Optional.ofNullable(tile).map(Tile::getType);
    }
}
