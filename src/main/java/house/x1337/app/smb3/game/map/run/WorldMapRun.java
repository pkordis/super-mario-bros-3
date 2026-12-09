package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.PlayerIdentityType;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.SoundEffect;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * One run of a world map in the tester: the map, its Levels and NPCs, the world intro, the brothers' patrol, where the
 * player walks, the Levels cleared so far and by whom, and the player's power-up between levels. None of it is stored.
 * See kb/world-map-runtime.md.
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
    private final Map<String, PlayerIdentityType> levelClearers = new HashMap<>();
    private final WorldMapIntro intro = new WorldMapIntro();
    private PlayerMode mode = SHRUNK;
    private Level enteredLevel;
    private WorldMapPanelFlip panelFlip;
    private WorldMapReturn levelReturn;
    private PlayerIdentityType lastClearer;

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
        return findLevelAt(cell).filter(level -> !isCleared(level)).isPresent();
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

    /** The Level of the brother the player stands on, met walking or by his march, unless the brothers march. */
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
     * Back on the map: a cleared Level lets the player pass, a beaten brother leaves the map, a numbered panel will
     * flip over to its clearer's initial, and the power-up the player finished with is kept. A player who died comes
     * back small, and steps back from a brother who won. The map then runs its {@link WorldMapReturn}, where the
     * brothers march unless the Level was one that keeps the turn.
     *
     * @param clearer the player who took the level's card, {@code null} when unknown; ignored when the Level was not
     *                cleared
     */
    public void returnFromLevel(
        final boolean cleared,
        final PlayerMode modeAtTheEnd,
        final PlayerIdentityType clearer
    ) {
        if (enteredLevel == null) {
            return;
        }
        intro.skip();
        panelFlip = null;
        lastClearer = cleared ? clearer : null;
        final Optional<WorldMapBrother> brother = patrol.findBrotherOf(enteredLevel);
        if (cleared) {
            levelClearers.put(enteredLevel.getId(), clearer);
            brother.ifPresent(WorldMapBrother::defeat);
            if (clearer != null && isNumberedPanel(enteredLevel)) {
                panelFlip = new WorldMapPanelFlip(enteredLevel, new ClearedPanel(clearer));
            }
        }
        mode = cleared ? modeAtTheEnd : SHRUNK;
        if (!cleared && brother.isPresent()) {
            walk.returnToStepStart();
        } else {
            walk.stand();
        }
        patrol.standOnTheCells();
        levelReturn = new WorldMapReturn(cleared, !cleared || !keepsTheTurn(enteredLevel), panelFlip, patrol);
        enteredLevel = null;
    }

    /**
     * Runs one tick of the map's own sequence: the world intro first, then the sequence after a level, then the
     * brothers' patrol.
     *
     * @param playerOnScreen the top left corner of the player's cell on the screen, where the intro's stars land
     * @return a sound to play on this tick
     */
    public Optional<SoundEffect> tick(final Coordinates playerOnScreen) {
        if (intro.isUnderway()) {
            return intro.tick(playerOnScreen);
        }
        if (levelReturn != null && levelReturn.isUnderway()) {
            return levelReturn.tick(walk.cell());
        }
        return patrol.tick(walk.cell());
    }

    /** @return whether the player must wait: through the world intro and the sequence after a level */
    public boolean holdsThePlayer() {
        return intro.isUnderway() || levelReturn != null && levelReturn.isUnderway();
    }

    /** @return whether the map shows the player as a badge: all through the sequence after a level */
    public boolean showsTheBadge() {
        return levelReturn != null && levelReturn.isUnderway();
    }

    /** @return whether the map's music waits for the sequence after a clear to end */
    public boolean holdsTheMusic() {
        return levelReturn != null && levelReturn.isClearUnderway();
    }

    /**
     * @param mapPlayer whose badge it is after a death, or when the level's clearer is not known
     * @return the badge shown in the player's place while the sequence after a level runs
     */
    public Optional<WorldMapBadge> findBadge(final PlayerIdentityType mapPlayer) {
        if (!showsTheBadge()) {
            return Optional.empty();
        }
        return Optional.of(new WorldMapBadge(lastClearer != null ? lastClearer : mapPlayer));
    }

    public Optional<WorldMapReturn> getLevelReturn() {
        return Optional.ofNullable(levelReturn);
    }

    public Optional<WorldMapPanelFlip> getPanelFlip() {
        return Optional.ofNullable(panelFlip);
    }

    public boolean isCleared(final Level level) {
        return levelClearers.containsKey(level.getId());
    }

    /** @return the panel a cleared numbered Level shows, once it has flipped over */
    public Optional<ClearedPanel> findClearedPanelOf(final Level level) {
        if (!isNumberedPanel(level) || !isCleared(level)) {
            return Optional.empty();
        }
        if (panelFlip != null && panelFlip.getLevel().equals(level) && panelFlip.isUnderway()) {
            return Optional.empty();
        }
        return Optional.ofNullable(levelClearers.get(level.getId())).map(ClearedPanel::new);
    }

    private boolean isNumberedPanel(final Level level) {
        return level.getAnchor() == TILE
            && isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(TileType::isNumberedLevelTile).isPresent();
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
        return levels.stream().anyMatch(level -> level.isAt(TILE, cell) && isCleared(level));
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
