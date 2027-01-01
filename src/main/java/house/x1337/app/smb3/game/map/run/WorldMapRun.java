package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.LevelType;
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
import java.util.HashSet;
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
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.GREEN;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.ORANGE;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.RED;

/**
 * One run of a world map in the tester: the map, its Levels and NPCs, the world intro, the brothers' patrol, where the
 * player walks, the Levels cleared so far and by whom, and the player's power-up between levels. None of it is stored.
 * See kb/world-map-runtime.md.
 */
@Getter
@Prototype
public final class WorldMapRun implements WorldMapGround, WorldMapPatrolGround {
    private static final List<ClearedPanelColour> TILE_COLOURS = List.of(ORANGE, GREEN, RED);
    private static final Set<EnemyType> NPCS_KEEPING_THE_TURN = Set.of(N_SPADE, WHITE_TOAD_HOUSE);
    private static final Set<TileType> TILES_CLEARED_BY_A_POOF = Set.of(MAP_TOAD_HOUSE, MAP_SPADE_PANEL);
    private static final Set<TileType> TILES_KEEPING_THE_TURN = Set.of(MAP_TOAD_HOUSE, MAP_SPADE_PANEL, MAP_PIPE);
    private static final Set<TileType> TILES_NO_BROTHER_LANDS_ON = Set.of(MAP_START, MAP_PIPE, MAP_SPADE_PANEL);

    private final WorldMap worldMap;
    private final List<Level> levels;
    private final List<WorldMapNpc> nonPlayableCharacters;
    private final List<WorldMapNpc> stillNonPlayableCharacters;
    private final List<WorldMapNpc> brotherVariants;
    private final WorldMapPatrol patrol;
    private final WorldMapWalk walk;
    private final Map<String, PlayerIdentityType> levelClearers = new HashMap<>();
    private final Map<String, ClearedPanel> clearedPanels = new HashMap<>();
    private final Set<Coordinates> openedLocks = new HashSet<>();
    private final WorldMapIntro intro = new WorldMapIntro();
    private PlayerMode mode = SHRUNK;
    private Level enteredLevel;
    private WorldMapClearEffect clearEffect;
    private WorldMapReturn levelReturn;
    private WorldMapLockBust lockBust;
    private PlayerIdentityType lastClearer;
    private Coordinates lastSafePosition;

    public WorldMapRun(
        final WorldMapEditorTab tab,
        final List<WorldMapNpc> nonPlayableCharacters
    ) {
        this.worldMap = tab.toWorldMap();
        this.levels = withSpadeGames(tab.getLevels());
        this.nonPlayableCharacters = List.copyOf(nonPlayableCharacters);
        this.stillNonPlayableCharacters = nonPlayableCharacters.stream()
            .filter(npc -> !isBrother(npc) && !isBrotherVariant(npc))
            .toList();
        this.brotherVariants = nonPlayableCharacters.stream().filter(this::isBrotherVariant).toList();
        this.patrol = new WorldMapPatrol(
            brothersOf(nonPlayableCharacters),
            stillNonPlayableCharacters.stream().map(WorldMapNpc::cell).collect(Collectors.toSet()),
            this,
            new Random()
        );
        this.walk = new WorldMapWalk(tab.findStartTileCells().getFirst().toTileSpriteSize());
        this.lastSafePosition = tab.findStartTileCells().getFirst().toTileSpriteSize();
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
            && typeAt(ACTIVE_MAP_OBJECTS, cell).filter(type -> type == MAP_LOCK_GATE).isEmpty()
            && findClosedLockAt(cell).isEmpty();
    }

    /** @return the lock NPC on {@code cell} that no cleared fortress has opened yet */
    public Optional<WorldMapNpc> findClosedLockAt(final Coordinates cell) {
        return stillNonPlayableCharacters.stream()
            .filter(npc -> isLock(npc) && npc.cell().equals(cell) && !openedLocks.contains(cell))
            .findFirst();
    }

    /** @return whether the map's picture shows {@code npc}: any still NPC but an opened lock */
    public boolean showsStill(final WorldMapNpc npc) {
        return !isLock(npc) || !openedLocks.contains(npc.cell());
    }

    public Optional<WorldMapLockBust> getLockBust() {
        return Optional.ofNullable(lockBust);
    }

    /** An uncleared Level stops the player, but for a spade panel, which can be walked past without playing it. */
    @Override
    public boolean blocksPassage(final Coordinates cell) {
        return findLevelAt(cell).filter(level -> !isCleared(level) && !isSpadeGame(level)).isPresent();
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
     * tile is gone, or that has no level scene, is not there; a spade panel's runs the spade game instead of a scene.
     * A brother's Level is entered by meeting him instead.
     */
    public Optional<Level> findLevelAt(final Coordinates cell) {
        return levels.stream()
            .filter(level -> level.getCell().equals(cell) && (level.getLevelSceneId() != null || isSpadeGame(level)))
            .filter(level -> patrol.findBrotherOf(level).isEmpty() && sitsOnItsAnchor(level))
            .min(Comparator.comparing(level -> level.getAnchor() == NPC ? 0 : 1));
    }

    /** The Level of the brother the player stands on, met walking or by his march, unless the brothers march. */
    public Optional<Level> findBrotherLevelMet() {
        return patrol.findMetBy(walk.getCoordinates())
            .flatMap(WorldMapBrother::getLevel)
            .filter(level -> battleOf(level).getLevelSceneId() != null);
    }

    /**
     * The Level whose scene and time a fight with a brother runs: that of the Hammer Bro variant on the brother's cell
     * when it is for him, else his own. For any Level that is not a brother's, the Level itself.
     */
    public Level battleOf(final Level level) {
        final Optional<Coordinates> cell = patrol.findBrotherOf(level).map(WorldMapBrother::getCell);
        if (cell.isEmpty()) {
            return level;
        }
        return brotherVariants.stream()
            .filter(npc -> npc.cell().equals(cell.get()))
            .flatMap(npc -> levels.stream().filter(variant -> variant.isAt(NPC, npc.cell())))
            .filter(variant -> variant.getBrotherLevelIds().contains(level.getId()))
            .findFirst()
            .orElse(level);
    }

    /** The player stops where they are, even halfway through a step, as on meeting a brother. */
    public void enter(final Level level) {
        enteredLevel = level;
        walk.stand();
    }

    /** @return the map's world number, or {@code world} for a map stored before it had one */
    public int worldNumberOr(final int world) {
        return worldMap.getNumber() > 0 ? worldMap.getNumber() : world;
    }

    public boolean isInLevel() {
        return enteredLevel != null;
    }

    public void takePowerUp(final PlayerMode powerUp) {
        mode = powerUp;
    }

    /**
     * Back on the map: a cleared Level lets the player pass, a beaten brother leaves the map, a numbered panel will
     * flip over to its clearer's initial, a Toad House or a spade panel poof into it, a fortress crumble to rubble and
     * open its lock, and the power-up the player finished with is kept. Where a cleared Level other than a Toad House
     * or a bonus game left the player is where a later death skids them back to. A player who died comes back small and
     * skids back there. The map then runs its {@link WorldMapReturn}, where the brothers march unless the Level was one
     * that keeps the turn.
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
        clearEffect = null;
        lockBust = null;
        lastClearer = cleared ? clearer : null;
        final Optional<WorldMapBrother> brother = patrol.findBrotherOf(enteredLevel);
        walk.stand();
        WorldMapSkid skid = null;
        if (cleared) {
            levelClearers.put(enteredLevel.getId(), clearer);
            brother.ifPresent(WorldMapBrother::defeat);
            clearEffect = clearEffectOf(enteredLevel, clearer).orElse(null);
            if (clearEffect != null) {
                clearedPanels.put(enteredLevel.getId(), clearEffect.getClearedPanel());
            }
            lockBust = lockOpenedBy(enteredLevel).orElse(null);
            if (!isToadHouseOrBonus(enteredLevel)) {
                lastSafePosition = Coordinates.of(walk.getCoordinates().x(), walk.getCoordinates().y());
            }
        } else {
            skid = new WorldMapSkid(walk.getCoordinates(), lastSafePosition);
        }
        mode = cleared ? modeAtTheEnd : SHRUNK;
        patrol.standOnTheCells();
        levelReturn = new WorldMapReturn(
            cleared, !cleared || !keepsTheTurn(enteredLevel), clearEffect, patrol, skid, lockBust);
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

    /** @return whether the map shows the player as a badge: the sequence after a level, but for the skid back */
    public boolean showsTheBadge() {
        return levelReturn != null && levelReturn.showsTheBadge();
    }

    public boolean isSkidding() {
        return levelReturn != null && levelReturn.isSkidding();
    }

    /** @return whether the map's music waits for the sequence after a level to end */
    public boolean holdsTheMusic() {
        return levelReturn != null && levelReturn.isUnderway();
    }

    /**
     * @param mapPlayer whose badge it is after a death, or when the level's clearer is not known
     * @return the badge of the sequence after a level, for as long as it runs; {@link #showsTheBadge()} says on which
     *         ticks it shows
     */
    public Optional<WorldMapBadge> findBadge(final PlayerIdentityType mapPlayer) {
        if (levelReturn == null || !levelReturn.isUnderway()) {
            return Optional.empty();
        }
        return Optional.of(new WorldMapBadge(lastClearer != null ? lastClearer : mapPlayer));
    }

    public Optional<WorldMapReturn> getLevelReturn() {
        return Optional.ofNullable(levelReturn);
    }

    public Optional<WorldMapClearEffect> getClearEffect() {
        return Optional.ofNullable(clearEffect);
    }

    public boolean isToadHouse(final Level level) {
        return level.getAnchor() == TILE
            && isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(type -> type == MAP_TOAD_HOUSE).isPresent();
    }

    /** @return whether the Level is a fortress, whose scenes are drawn with the fortress sprites */
    public boolean isFortress(final Level level) {
        return level.getType() == LevelType.FORTRESS;
    }

    /** @return whether the Level sits on a spade panel, which plays the spade game */
    public boolean isSpadeGame(final Level level) {
        return level.getAnchor() == TILE
            && isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(type -> type == MAP_SPADE_PANEL).isPresent();
    }

    public boolean isCleared(final Level level) {
        return levelClearers.containsKey(level.getId());
    }

    /** @return the picture a cleared Level tile shows, once its clear effect is over */
    public Optional<ClearedPanel> findClearedPanelOf(final Level level) {
        if (!isCleared(level)) {
            return Optional.empty();
        }
        if (clearEffect != null && clearEffect.getLevel().equals(level) && clearEffect.isUnderway()) {
            return Optional.empty();
        }
        return Optional.ofNullable(clearedPanels.get(level.getId()));
    }

    /**
     * A numbered panel flips over to its clearer's initial, a Toad House or a spade panel poofs into it, in the tile's
     * colour, and a fortress crumbles to rubble whoever cleared it. Without a known clearer only the rubble plays.
     */
    private Optional<WorldMapClearEffect> clearEffectOf(
        final Level level,
        final PlayerIdentityType clearer
    ) {
        if (level.getAnchor() != TILE || !isOnTheMap(level.getCell())) {
            return Optional.empty();
        }
        final Tile tile = worldMap.getLayer(PATHS_AND_LEVELS).getTiles()[level.getCell().y()][level.getCell().x()];
        final TileType type = tile != null ? tile.getType() : null;
        if (tile != null && isFortress(level)) {
            return Optional.of(new WorldMapPoof(level, new ClearedPanel(clearer, colourOf(tile), true), true));
        }
        if (clearer == null || type == null) {
            return Optional.empty();
        }
        if (type.isNumberedLevelTile()) {
            return Optional.of(new WorldMapPanelFlip(level, new ClearedPanel(clearer)));
        }
        if (TILES_CLEARED_BY_A_POOF.contains(type)) {
            return Optional.of(new WorldMapPoof(level, new ClearedPanel(clearer, colourOf(tile), false), false));
        }
        return Optional.empty();
    }

    /** @return the colour whose own colours cover most of the tile, orange when none does */
    private ClearedPanelColour colourOf(final Tile tile) {
        final int[] pixels = tile.getDisplayArgbData();
        ClearedPanelColour best = ORANGE;
        int most = 0;
        for (final ClearedPanelColour colour : TILE_COLOURS) {
            final int count = pixels != null ? colour.pixelsIn(pixels) : 0;
            if (count > most) {
                best = colour;
                most = count;
            }
        }
        return best;
    }

    /** A cleared fortress opens its lock, if the lock is still on its cell and closed. */
    private Optional<WorldMapLockBust> lockOpenedBy(final Level level) {
        if (level.getLockCell() == null || !isFortress(level)) {
            return Optional.empty();
        }
        final Optional<WorldMapNpc> lock = findClosedLockAt(level.getLockCell());
        lock.ifPresent(npc -> openedLocks.add(npc.cell()));
        return lock.map(npc -> new WorldMapLockBust(npc.cell()));
    }

    private boolean isLock(final WorldMapNpc npc) {
        return npc.stamp().getEnemyType() != null && npc.stamp().getEnemyType().isMapLock();
    }

    private boolean isBrother(final WorldMapNpc npc) {
        return npc.stamp().getEnemyType() != null && npc.stamp().getEnemyType().isMapBrother();
    }

    private boolean isBrotherVariant(final WorldMapNpc npc) {
        return npc.stamp().getEnemyType() != null && npc.stamp().getEnemyType().isMapBrotherVariant();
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
        return isBonusLevel(level, TILES_KEEPING_THE_TURN);
    }

    private boolean isToadHouseOrBonus(final Level level) {
        return isBonusLevel(level, TILES_CLEARED_BY_A_POOF);
    }

    /** @return whether the Level is a Toad House or bonus NPC's, or sits on one of {@code tileTypes} */
    private boolean isBonusLevel(
        final Level level,
        final Set<TileType> tileTypes
    ) {
        if (level.getAnchor() == NPC) {
            return stillNonPlayableCharacters.stream()
                .anyMatch(npc -> npc.cell().equals(level.getCell())
                    && NPCS_KEEPING_THE_TURN.contains(npc.stamp().getEnemyType()));
        }
        return isOnTheMap(level.getCell())
            && typeAt(PATHS_AND_LEVELS, level.getCell()).filter(tileTypes::contains).isPresent();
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
            && typeAt(PATHS_AND_LEVELS, level.getCell())
            .filter(type -> type.isLevelTile() || type == MAP_SPADE_PANEL)
            .isPresent();
    }

    /** @return the tab's Levels and a Level for every spade panel without one, as a spade panel needs no record */
    private List<Level> withSpadeGames(final List<Level> stored) {
        final List<Level> all = new ArrayList<>(stored);
        if (worldMap.getLayer(PATHS_AND_LEVELS) == null) {
            return List.copyOf(all);
        }
        final Tile[][] tiles = worldMap.getLayer(PATHS_AND_LEVELS).getTiles();
        for (int row = 0; row < tiles.length; row++) {
            for (int column = 0; column < tiles[row].length; column++) {
                final Tile tile = tiles[row][column];
                final Coordinates cell = Coordinates.of(column, row);
                if (tile != null
                    && tile.getType() == MAP_SPADE_PANEL
                    && stored.stream().noneMatch(level -> level.isAt(TILE, cell))) {
                    all.add(Level.builder()
                        .worldMapId(worldMap.getId())
                        .anchor(TILE)
                        .cell(cell)
                        .time(0)
                        .build());
                }
            }
        }
        return List.copyOf(all);
    }

    private Optional<TileType> typeAt(
        final WorldMapLayerType layerType,
        final Coordinates cell
    ) {
        final Tile tile = worldMap.getLayer(layerType).getTiles()[cell.y()][cell.x()];
        return Optional.ofNullable(tile).map(Tile::getType);
    }
}
