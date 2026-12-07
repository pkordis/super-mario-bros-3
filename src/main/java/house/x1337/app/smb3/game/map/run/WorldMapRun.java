package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BRIDGE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LOCK_GATE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PIPE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_SPADE_PANEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_START;
import static house.x1337.app.smb3.enumeration.TileType.MAP_TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.N_SPADE;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.WHITE_TOAD_HOUSE;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.FORBIDDEN;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.MARCH_OVER;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.STOP;

/**
 * One run of a world map in the tester: the map, its Levels and NPCs, the brothers' patrol, where the player walks,
 * the Levels cleared so far and the player's power-up between levels. None of it is stored. See
 * kb/world-map-runtime.md.
 */
@Getter
@Prototype
public final class WorldMapRun implements WorldMapGround, WorldMapPatrolGround {
    private static final Set<TileType> TILES_KEEPING_THE_TURN = Set.of(MAP_TOAD_HOUSE, MAP_SPADE_PANEL, MAP_PIPE);
    private static final Set<TileType> TILES_NO_BROTHER_LANDS_ON = Set.of(MAP_START, MAP_PIPE, MAP_SPADE_PANEL);
    private static final Set<EnemyType> NPCS_KEEPING_THE_TURN = Set.of(N_SPADE, WHITE_TOAD_HOUSE);

    private final WorldMap worldMap;
    private final List<Level> levels;
    private final List<WorldMapNpc> nonPlayableCharacters;
    private final List<WorldMapNpc> stillNonPlayableCharacters;
    private final WorldMapPatrol patrol;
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
        this.stillNonPlayableCharacters = nonPlayableCharacters.stream().filter(npc -> !isBrother(npc)).toList();
        this.patrol = new WorldMapPatrol(
            brothersOf(nonPlayableCharacters),
            stillNonPlayableCharacters.stream().map(WorldMapNpc::cell).collect(Collectors.toSet()),
            this,
            new Random()
        );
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
     * A brother avoids the Start tile, pipes, spade panels and cleared Levels, marches over the other level tiles,
     * and stops anywhere else on the map.
     */
    @Override
    public BrotherLanding brotherLandingOn(final Coordinates cell) {
        if (!isOnTheMap(cell)) {
            return FORBIDDEN;
        }
        final Optional<TileType> type = typeAt(PATHS_AND_LEVELS, cell);
        if (type.filter(TILES_NO_BROTHER_LANDS_ON::contains).isPresent() || isClearedLevelTile(cell)) {
            return FORBIDDEN;
        }
        return type.filter(TileType::isLevelTile).isPresent() ? MARCH_OVER : STOP;
    }

    /**
     * The Level the player enters on {@code cell} with A: an NPC's before a level tile's. A Level whose NPC or level
     * tile is gone, or that has no level scene, is not there. A brother's Level is entered by meeting him instead.
     */
    public Optional<Level> findLevelAt(final Coordinates cell) {
        return levels.stream()
            .filter(level -> level.getCell().equals(cell) && level.getLevelSceneId() != null)
            .filter(level -> patrol.findBrotherOf(level).isEmpty() && sitsOnItsAnchor(level))
            .min(Comparator.comparing(level -> level.getAnchor() == NPC ? 0 : 1));
    }

    /** The Level of the brother the player stands on, met walking or by his march, once the brothers have settled. */
    public Optional<Level> findBrotherLevelMet() {
        return patrol.findMetBy(walk.getCoordinates())
            .flatMap(WorldMapBrother::getLevel)
            .filter(level -> level.getLevelSceneId() != null);
    }

    /** The player stops where they are, even halfway through a step, as on meeting a brother. */
    public void enter(final Level level) {
        enteredLevel = level;
        walk.stand();
    }

    public boolean isInLevel() {
        return enteredLevel != null;
    }

    /**
     * Back on the map: a cleared Level lets the player pass, a beaten brother leaves the map, and the power-up the
     * player finished with is kept. A player who died comes back small, and steps back from a brother who won. The
     * brothers then march, unless the Level was one that keeps the turn.
     */
    public void returnFromLevel(
        final boolean cleared,
        final PlayerMode modeAtTheEnd
    ) {
        if (enteredLevel == null) {
            return;
        }
        final Optional<WorldMapBrother> brother = patrol.findBrotherOf(enteredLevel);
        if (cleared) {
            clearedLevelIds.add(enteredLevel.getId());
            brother.ifPresent(WorldMapBrother::defeat);
        }
        mode = cleared ? modeAtTheEnd : SHRUNK;
        if (!cleared && brother.isPresent()) {
            walk.returnToStepStart();
        } else {
            walk.stand();
        }
        if (!cleared || !keepsTheTurn(enteredLevel)) {
            patrol.marchAfterTheTurn();
        }
        enteredLevel = null;
    }

    private boolean isBrother(final WorldMapNpc npc) {
        return npc.stamp().getEnemyType() != null && npc.stamp().getEnemyType().isMapBrother();
    }

    private List<WorldMapBrother> brothersOf(final List<WorldMapNpc> npcs) {
        final List<WorldMapBrother> brothers = new ArrayList<>();
        for (final WorldMapNpc npc : npcs.stream().filter(this::isBrother).toList()) {
            final WorldMapBrother brother = new WorldMapBrother(npc, brothers.size() % 2 == 1);
            levels.stream()
                .filter(level -> level.isAt(NPC, npc.cell()))
                .findFirst()
                .ifPresent(brother::setLevel);
            brothers.add(brother);
        }
        return brothers;
    }

    private boolean keepsTheTurn(final Level level) {
        if (level.getAnchor() == NPC) {
            return stillNonPlayableCharacters.stream()
                .anyMatch(npc -> npc.cell().equals(level.getCell())
                    && NPCS_KEEPING_THE_TURN.contains(npc.stamp().getEnemyType()));
        }
        return isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(TILES_KEEPING_THE_TURN::contains).isPresent();
    }

    private boolean isClearedLevelTile(final Coordinates cell) {
        return levels.stream().anyMatch(level -> level.isAt(TILE, cell) && clearedLevelIds.contains(level.getId()));
    }

    private boolean sitsOnItsAnchor(final Level level) {
        final LevelAnchor anchor = level.getAnchor();
        if (anchor == NPC) {
            return stillNonPlayableCharacters.stream().anyMatch(npc -> npc.cell().equals(level.getCell()));
        }
        return isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(TileType::isLevelTile).isPresent();
    }

    private Optional<TileType> typeAt(
        final WorldMapLayerType layerType,
        final Coordinates cell
    ) {
        final Tile tile = worldMap.getLayer(layerType).getTiles()[cell.y()][cell.x()];
        return Optional.ofNullable(tile).map(Tile::getType);
    }
}
