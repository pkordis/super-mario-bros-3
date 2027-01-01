package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.LUIGI;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BRIDGE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_CASTLE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_FORTRESS;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LOCK_GATE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PIPE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_SPADE_PANEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_START;
import static house.x1337.app.smb3.enumeration.TileType.MAP_TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO_VARIANT;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.N_SPADE;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.FORBIDDEN;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.MARCH_OVER;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.STOP;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.ORANGE;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.RED;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Paths and bridges can be walked, a lock cannot. A Level is entered on its cell while its tile or NPC is there and it
 * has a scene; an NPC's comes first, and a brother's is entered by meeting him. A Level holds the player until it is
 * cleared, and a death sends them back small. Back from a level the map runs its sequence, with the player shown as a
 * badge and the music held after a clear; a lost turn sets the brothers marching, and a beaten one leaves the map.
 */
class WorldMapRunTest {
    private static final Coordinates START = of(2, 2);
    private static final Coordinates LEVEL_CELL = of(4, 2);
    private static final Coordinates LOCK_CELL = of(3, 3);
    private static final Color ORANGE_TILE_COLOUR = new Color(247, 164, 20);
    private static final Color RED_TILE_COLOUR = new Color(183, 41, 19);

    private final WorldMap worldMap = blankMap(8, 5);
    private final List<Level> levels = new ArrayList<>();
    private final List<WorldMapNpc> npcs = new ArrayList<>();
    private final Level tileLevel = Level.builder()
        .id("tile-level")
        .anchor(TILE)
        .cell(LEVEL_CELL)
        .number(1)
        .levelSceneId("scene-1")
        .build();

    @BeforeEach
    void prepare() {
        put(PATHS_AND_LEVELS, START, MAP_START);
        put(PATHS_AND_LEVELS, of(3, 2), MAP_PATH);
        put(PATHS_AND_LEVELS, LEVEL_CELL, MAP_LEVEL);
        put(PATHS_AND_LEVELS, of(5, 2), MAP_BRIDGE);
        put(BACKGROUND, of(6, 2), MAP_LAND);
        levels.add(tileLevel);
    }

    @Test
    @DisplayName("Paths and bridges can be walked; a lock over a path, land, a level tile and off the map cannot")
    void whatCanBeWalked() {
        // Prepare
        put(PATHS_AND_LEVELS, of(3, 3), MAP_PATH);
        put(ACTIVE_MAP_OBJECTS, of(3, 3), MAP_LOCK_GATE);
        final WorldMapRun run = run();

        // Execute & Verify
        assertThat(run.isWalkable(of(3, 2))).isTrue();
        assertThat(run.isWalkable(of(5, 2))).isTrue();
        assertThat(run.isWalkable(of(3, 3))).as("Locked").isFalse();
        assertThat(run.isWalkable(of(6, 2))).as("Land").isFalse();
        assertThat(run.isWalkable(LEVEL_CELL)).isFalse();
        assertThat(run.isWalkable(of(-1, 2))).isFalse();
        assertThat(run.isWalkable(of(8, 2))).isFalse();
    }

    @Test
    @DisplayName("The Level of a level tile is found on its cell, and not once the tile is gone")
    void aTileLevelNeedsItsTile() {
        // Prepare
        final WorldMapRun run = run();

        // Execute & Verify
        assertThat(run.findLevelAt(LEVEL_CELL)).contains(tileLevel);
        assertThat(run.findLevelAt(of(3, 2))).isEmpty();
        put(PATHS_AND_LEVELS, LEVEL_CELL, MAP_PATH);
        assertThat(run.findLevelAt(LEVEL_CELL)).as("Painted over").isEmpty();
    }

    @Test
    @DisplayName("A Level without a scene is not entered")
    void aLevelNeedsAScene() {
        // Prepare
        levels.set(0, tileLevel.toBuilder().levelSceneId(null).build());

        // Execute & Verify
        assertThat(run().findLevelAt(LEVEL_CELL)).isEmpty();
        assertThat(run().blocksPassage(LEVEL_CELL)).isFalse();
    }

    @Test
    @DisplayName("An NPC's Level comes before the tile's under it, and needs the NPC")
    void anNpcLevelComesFirst() {
        // Prepare
        final Level npcLevel = npcLevelAt(LEVEL_CELL);
        levels.add(npcLevel);
        final WorldMapRun withoutTheNpc = run();
        npcs.add(npcAt(LEVEL_CELL, N_SPADE));

        // Execute
        final WorldMapRun withTheNpc = run();

        // Verify
        assertThat(withTheNpc.findLevelAt(LEVEL_CELL)).contains(npcLevel);
        assertThat(withoutTheNpc.findLevelAt(LEVEL_CELL)).contains(tileLevel);
    }

    @Test
    @DisplayName("A cleared Level lets the player pass and keeps the power-up the level ended with")
    void aClearedLevelLetsThePlayerPass() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(true, RACCOON, MARIO);

        // Verify
        assertThat(run.isInLevel()).isFalse();
        assertThat(run.blocksPassage(LEVEL_CELL)).isFalse();
        assertThat(run.getMode()).isEqualTo(RACCOON);
        assertThat(run.getWalk().cell()).as("Still on the start").isEqualTo(START);
    }

    @Test
    @DisplayName("After a death the Level still holds the player, who comes back small")
    void aDeathLeavesTheLevelBlocking() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(false, RACCOON, MARIO);

        // Verify
        assertThat(run.blocksPassage(LEVEL_CELL)).isTrue();
        assertThat(run.getMode()).isEqualTo(SHRUNK);
        assertThat(run.isInLevel()).isFalse();
    }

    @Test
    @DisplayName("A cleared numbered panel waits 14 ticks, flips over, then shows its clearer's initial on tick 27")
    void aClearedPanelFlipsToItsClearer() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(true, SHRUNK, LUIGI);
        final List<Integer> soundTicks = new ArrayList<>();
        Optional<ClearedPanel> afterTick26 = Optional.empty();
        for (int tick = 1; tick <= 27; tick++) {
            if (run.tick(of(0, 0)).isPresent()) {
                soundTicks.add(tick);
            }
            if (tick == 26) {
                afterTick26 = run.findClearedPanelOf(tileLevel);
            }
        }

        // Verify
        assertThat(run.getClearEffect()).map(WorldMapClearEffect::getLevel).contains(tileLevel);
        assertThat(soundTicks).as("The flip's sound").containsExactly(15);
        assertThat(afterTick26).as("Not yet flipped").isEmpty();
        assertThat(run.findClearedPanelOf(tileLevel)).contains(new ClearedPanel(LUIGI));
        assertThat(run.holdsThePlayer()).as("The sequence runs on").isTrue();
    }

    @Test
    @DisplayName("After a cleared numbered panel the badge shows and the music waits 52 ticks, holding the player")
    void theSequenceAfterAClearedPanel() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, LUIGI);
        final boolean badgeBefore = run.showsTheBadge();

        // Execute
        tick(run, 51);
        final boolean heldOnTick51 = run.holdsThePlayer() && run.holdsTheMusic() && run.showsTheBadge();
        tick(run, 1);

        // Verify
        assertThat(badgeBefore).as("Shown from the return, through the fade-in").isTrue();
        assertThat(heldOnTick51).isTrue();
        assertThat(run.holdsThePlayer()).isFalse();
        assertThat(run.holdsTheMusic()).isFalse();
        assertThat(run.showsTheBadge()).isFalse();
        assertThat(run.findBadge(MARIO)).isEmpty();
    }

    @Test
    @DisplayName("After clearing a castle the clear effect stage takes 1 tick: 40 ticks in all")
    void theSequenceWithoutAClearEffect() {
        // Prepare
        put(PATHS_AND_LEVELS, of(2, 4), MAP_CASTLE);
        final Level castle = tileLevel.toBuilder().id("castle").cell(of(2, 4)).build();
        levels.add(castle);
        final WorldMapRun run = run();
        run.enter(castle);
        run.returnFromLevel(true, SHRUNK, MARIO);

        // Execute
        tick(run, 39);
        final boolean heldOnTick39 = run.holdsThePlayer();
        tick(run, 1);

        // Verify
        assertThat(heldOnTick39).isTrue();
        assertThat(run.holdsThePlayer()).isFalse();
    }

    @Test
    @DisplayName("The badge is the clearer's, or the map player's when the clearer is not known")
    void theBadgeIsTheClearers() {
        // Prepare
        final WorldMapRun run = run();

        // Execute & Verify
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, LUIGI);
        assertThat(run.findBadge(MARIO)).contains(new WorldMapBadge(LUIGI));
        assertThat(new WorldMapBadge(LUIGI).path()).isEqualTo("sprites/map/badge/l.png");
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, null);
        assertThat(run.findBadge(MARIO)).contains(new WorldMapBadge(MARIO));
    }

    @Test
    @DisplayName("After a death the player skids back, then their badge shows through the march and 8 ticks; the music "
        + "waits for it all")
    void theSequenceAfterADeath() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);
        run.returnFromLevel(false, SHRUNK, MARIO);

        // Execute
        final Optional<WorldMapBadge> badgeOnTheBuild = run.findBadge(LUIGI);
        final boolean badgeShownDuringTheSkid = run.showsTheBadge();
        final boolean musicHeld = run.holdsTheMusic();
        tick(run, 32);
        final boolean badgeShownAfterTheSkid = run.showsTheBadge();
        tick(run, 8);
        final boolean heldOnTick40 = run.holdsThePlayer() && run.showsTheBadge() && run.holdsTheMusic();
        tick(run, 1);

        // Verify
        assertThat(badgeOnTheBuild)
            .as("The map is built before the skid, so the badge is there from the start; no clearer after a death")
            .contains(new WorldMapBadge(LUIGI));
        assertThat(badgeShownDuringTheSkid).as("The player shows while skidding").isFalse();
        assertThat(musicHeld).isTrue();
        assertThat(badgeShownAfterTheSkid).isTrue();
        assertThat(heldOnTick40).isTrue();
        assertThat(run.holdsThePlayer()).as("32 ticks of skid, a 1-tick march with no brother, then 8 ticks").isFalse();
        assertThat(run.showsTheBadge()).isFalse();
        assertThat(run.holdsTheMusic()).isFalse();
    }

    @Test
    @DisplayName("A death with no Level cleared skids the player back to the start in 32 ticks")
    void aDeathSkidsBackToTheStart() {
        // Prepare
        final WorldMapRun run = run();
        walkRight(run);
        run.enter(tileLevel);
        run.returnFromLevel(false, SHRUNK, MARIO);

        // Execute
        tick(run, 31);
        final Coordinates onTick31 = run.getWalk().cell();
        tick(run, 1);

        // Verify
        assertThat(onTick31).isEqualTo(of(2, 2));
        assertThat(run.getWalk().getCoordinates()).isEqualTo(START.toTileSpriteSize());
    }

    @Test
    @DisplayName("A death skids the player back to the last cleared Level, wherever it is")
    void aDeathSkidsBackToTheLastClearedLevel() {
        // Prepare
        final WorldMapRun run = runWithASecondLevel();
        walkRight(run);
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, MARIO);
        tick(run, 100);
        walkRight(run);
        run.enter(run.findLevelAt(of(6, 2)).orElseThrow());

        // Execute
        run.returnFromLevel(false, SHRUNK, MARIO);
        tick(run, 32);

        // Verify
        assertThat(run.getWalk().getCoordinates()).isEqualTo(LEVEL_CELL.toTileSpriteSize());
    }

    @Test
    @DisplayName("A cleared Toad House is never where a death skids back to")
    void aToadHouseIsNotWhereADeathSkidsBackTo() {
        // Prepare
        put(PATHS_AND_LEVELS, LEVEL_CELL, MAP_TOAD_HOUSE);
        final WorldMapRun run = runWithASecondLevel();
        walkRight(run);
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, MARIO);
        tick(run, 100);
        walkRight(run);
        run.enter(run.findLevelAt(of(6, 2)).orElseThrow());

        // Execute
        run.returnFromLevel(false, SHRUNK, MARIO);
        tick(run, 32);

        // Verify
        assertThat(run.getWalk().getCoordinates()).isEqualTo(START.toTileSpriteSize());
    }

    @Test
    @DisplayName("A death after a clear shows the map player's badge, not the earlier clearer's")
    void aDeathForgetsTheLastClearer() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, LUIGI);
        tick(run, 52);
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(false, SHRUNK, LUIGI);
        tick(run, 32);

        // Verify
        assertThat(run.findBadge(MARIO)).contains(new WorldMapBadge(MARIO));
    }
    @Test
    @DisplayName("Back from a level the brothers stand on their cells, and stay there until they march")
    void theBrothersStandOnTheirCells() {
        // Prepare
        npcs.add(npcAt(of(6, 4), HAMMER_BRO));
        final WorldMapRun run = run();
        final WorldMapBrother brother = run.getPatrol().getBrothers().getFirst();
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(true, SHRUNK, MARIO);
        tick(run, 43);

        // Verify
        assertThat(brother.getPixel()).isEqualTo(of(6, 4).toTileSpriteSize());
        assertThat(run.getLevelReturn()).map(WorldMapReturn::getStage).contains(WorldMapReturnStage.MARCH);
    }

    @Test
    @DisplayName("No clear effect plays after a death, nor after clearing a castle or a pipe")
    void noClearEffectAfterADeathOrACastleOrAPipe() {
        // Prepare
        put(PATHS_AND_LEVELS, of(3, 0), MAP_CASTLE);
        put(PATHS_AND_LEVELS, of(4, 0), MAP_PIPE);
        final Level castle = tileLevel.toBuilder().id("castle").cell(of(3, 0)).build();
        final Level pipe = tileLevel.toBuilder().id("pipe").cell(of(4, 0)).build();
        levels.add(castle);
        levels.add(pipe);
        final WorldMapRun run = run();

        // Execute
        run.enter(tileLevel);
        run.returnFromLevel(false, SHRUNK, MARIO);
        final Optional<WorldMapClearEffect> afterADeath = run.getClearEffect();
        run.enter(castle);
        run.returnFromLevel(true, SHRUNK, MARIO);
        final Optional<WorldMapClearEffect> afterTheCastle = run.getClearEffect();
        run.enter(pipe);
        run.returnFromLevel(true, SHRUNK, MARIO);

        // Verify
        assertThat(afterADeath).isEmpty();
        assertThat(afterTheCastle).isEmpty();
        assertThat(run.getClearEffect()).isEmpty();
        assertThat(run.findClearedPanelOf(castle)).isEmpty();
        assertThat(run.findClearedPanelOf(pipe)).isEmpty();
    }

    @Test
    @DisplayName("A cleared Toad House poofs on tick 15 and shows its clearer's initial in its own orange on tick 39")
    void aToadHousePoofsIntoItsClearersInitial() {
        // Prepare
        put(PATHS_AND_LEVELS, of(3, 0), MAP_TOAD_HOUSE, ORANGE_TILE_COLOUR);
        final Level toadHouse = tileLevel.toBuilder().id("toad-house").cell(of(3, 0)).build();
        levels.add(toadHouse);
        final WorldMapRun run = run();
        run.enter(toadHouse);

        // Execute
        run.returnFromLevel(true, SHRUNK, LUIGI);
        final Map<Integer, SoundEffect> sounds = new HashMap<>();
        Optional<ClearedPanel> afterTick38 = Optional.empty();
        for (int tick = 1; tick <= 39; tick++) {
            final int current = tick;
            run.tick(of(0, 0)).ifPresent(sound -> sounds.put(current, sound));
            if (tick == 38) {
                afterTick38 = run.findClearedPanelOf(toadHouse);
            }
        }

        // Verify
        assertThat(run.getClearEffect()).containsInstanceOf(WorldMapPoof.class);
        assertThat(sounds).as("The poof's sound").containsExactly(Map.entry(15, TANOOKI));
        assertThat(afterTick38).as("Still poofing").isEmpty();
        assertThat(run.findClearedPanelOf(toadHouse)).contains(new ClearedPanel(LUIGI, ORANGE, false));
    }

    @Test
    @DisplayName("A red Toad House leaves a red initial")
    void aRedToadHouseLeavesARedInitial() {
        // Prepare
        put(PATHS_AND_LEVELS, of(3, 0), MAP_TOAD_HOUSE, RED_TILE_COLOUR);
        final Level toadHouse = tileLevel.toBuilder().id("toad-house").cell(of(3, 0)).build();
        levels.add(toadHouse);
        final WorldMapRun run = run();
        run.enter(toadHouse);

        // Execute
        run.returnFromLevel(true, SHRUNK, MARIO);

        // Verify
        assertThat(run.getClearEffect()).map(WorldMapClearEffect::getClearedPanel)
            .contains(new ClearedPanel(MARIO, RED, false));
    }

    @Test
    @DisplayName("A spade panel is a Level of its own, with no record, that never blocks the way: entered, cleared and "
        + "poofed into a red initial")
    void aSpadePanelNeedsNoLevel() {
        // Prepare
        put(PATHS_AND_LEVELS, of(3, 0), MAP_SPADE_PANEL, RED_TILE_COLOUR);
        final WorldMapRun run = run();
        final Optional<Level> spade = run.findLevelAt(of(3, 0));
        final boolean blocksBeforeItIsPlayed = run.blocksPassage(of(3, 0));

        // Execute
        run.enter(spade.orElseThrow());
        run.returnFromLevel(true, SHRUNK, MARIO);

        // Verify
        assertThat(blocksBeforeItIsPlayed).as("A spade panel can be walked past unplayed").isFalse();
        assertThat(run.isSpadeGame(spade.get())).isTrue();
        assertThat(spade.get().getNumber()).isZero();
        assertThat(spade.get().getLevelSceneId()).isNull();
        assertThat(run.isSpadeGame(tileLevel)).isFalse();
        assertThat(run.isCleared(spade.get())).isTrue();
        assertThat(run.blocksPassage(of(3, 0))).isFalse();
        assertThat(run.getClearEffect()).containsInstanceOf(WorldMapPoof.class);
        assertThat(run.getClearEffect()).map(WorldMapClearEffect::getClearedPanel)
            .contains(new ClearedPanel(MARIO, RED, false));
        assertThat(run.getLevelReturn()).map(WorldMapReturn::isTurnLost).contains(false);
        assertThat(run.getLastSafePosition()).as("Not where a death skids back to").isEqualTo(START.toTileSpriteSize());
    }

    @Test
    @DisplayName("A cleared fortress puffs silently and crumbles to rubble with the crumbling sound on tick 39")
    void aFortressCrumblesToRubble() {
        // Prepare
        put(PATHS_AND_LEVELS, of(2, 4), MAP_FORTRESS, RED_TILE_COLOUR);
        final Level fortress = tileLevel.toBuilder().id("fortress").cell(of(2, 4)).type(FORTRESS).build();
        levels.add(fortress);
        final WorldMapRun run = run();
        run.enter(fortress);

        // Execute
        run.returnFromLevel(true, SHRUNK, null);
        final Map<Integer, SoundEffect> sounds = new HashMap<>();
        for (int tick = 1; tick <= 39; tick++) {
            final int current = tick;
            run.tick(of(0, 0)).ifPresent(sound -> sounds.put(current, sound));
        }

        // Verify
        assertThat(sounds).as("Only the crumble, as the puff goes").containsExactly(Map.entry(39, BREAKING_BLOCK));
        assertThat(run.findClearedPanelOf(fortress)).as("Rubble, whoever cleared it")
            .contains(new ClearedPanel(null, RED, true));
        assertThat(new ClearedPanel(null, RED, true).path()).isEqualTo("sprites/map/level/cleared/red/rubble.png");
    }

    @Test
    @DisplayName("A lock NPC blocks its path until the fortress that opens it is cleared")
    void aLockOpensWithItsFortress() {
        // Prepare
        final Level fortress = fortressOpening(LOCK_CELL);
        final WorldMapNpc lock = npcAt(LOCK_CELL, EnemyType.LOCK);
        npcs.add(lock);
        final WorldMapRun run = run();
        final boolean walkableBefore = run.isWalkable(LOCK_CELL);
        run.enter(fortress);

        // Execute
        run.returnFromLevel(true, SHRUNK, MARIO);

        // Verify
        assertThat(walkableBefore).as("Closed").isFalse();
        assertThat(run.isWalkable(LOCK_CELL)).as("Opened").isTrue();
        assertThat(run.getLockBust()).map(WorldMapLockBust::getCell).contains(LOCK_CELL);
        assertThat(run.showsStill(lock)).as("Left out of the map's picture").isFalse();
    }

    @Test
    @DisplayName("The lock opens after the rubble: the flash, then the poof sound on tick 72, then the bonuses")
    void theLockOpensBetweenTheRubbleAndTheMarch() {
        // Prepare
        final Level fortress = fortressOpening(LOCK_CELL);
        npcs.add(npcAt(LOCK_CELL, EnemyType.LOCK));
        final WorldMapRun run = run();
        run.enter(fortress);
        run.returnFromLevel(true, SHRUNK, MARIO);
        final Map<Integer, SoundEffect> sounds = new HashMap<>();

        // Execute
        for (int tick = 1; tick <= 95; tick++) {
            final int current = tick;
            run.tick(of(0, 0)).ifPresent(sound -> sounds.put(current, sound));
        }
        final WorldMapReturnStage lastLockTick = run.getLevelReturn().orElseThrow().getStage();
        run.tick(of(0, 0));

        // Verify
        assertThat(sounds).containsExactly(Map.entry(39, BREAKING_BLOCK), Map.entry(72, TANOOKI));
        assertThat(lastLockTick).isEqualTo(WorldMapReturnStage.LOCKS);
        assertThat(run.getLevelReturn().orElseThrow().getStage()).isEqualTo(WorldMapReturnStage.BONUSES);
    }

    @Test
    @DisplayName("A fortress opens nothing when its lock is gone, and another Level opens no lock")
    void onlyAFortressOpensALockStillThere() {
        // Prepare
        final Level fortress = fortressOpening(LOCK_CELL);
        final Level panel = tileLevel.toBuilder().lockCell(LOCK_CELL).build();
        levels.set(0, panel);
        final WorldMapRun withoutTheLock = run();
        npcs.add(npcAt(LOCK_CELL, EnemyType.LOCK));
        final WorldMapRun withAPanel = run();
        withoutTheLock.enter(fortress);
        withAPanel.enter(panel);

        // Execute
        withoutTheLock.returnFromLevel(true, SHRUNK, MARIO);
        withAPanel.returnFromLevel(true, SHRUNK, MARIO);

        // Verify
        assertThat(withoutTheLock.getLockBust()).isEmpty();
        assertThat(withAPanel.getLockBust()).isEmpty();
        assertThat(withAPanel.isWalkable(LOCK_CELL)).as("Still closed").isFalse();
    }

    @Test
    @DisplayName("The run's world is the map's number, or the one it had for a map stored without a number")
    void theWorldIsTheMapsNumber() {
        // Execute & Verify
        assertThat(run().worldNumberOr(3)).as("Stored without a number").isEqualTo(3);
        worldMap.setNumber(5);
        assertThat(run().worldNumberOr(3)).isEqualTo(5);
    }

    @Test
    @DisplayName("The world intro holds the player until it is over, 175 ticks into the run")
    void theIntroHoldsThePlayer() {
        // Prepare
        final WorldMapRun run = run();
        final boolean heldAtTheStart = run.holdsThePlayer();

        // Execute
        for (int tick = 0; tick < 175; tick++) {
            run.tick(of(32, 64));
        }

        // Verify
        assertThat(heldAtTheStart).isTrue();
        assertThat(run.getIntro().isUnderway()).isFalse();
        assertThat(run.holdsThePlayer()).isFalse();
    }

    @Test
    @DisplayName("A brother avoids the Start, pipes, spade panels and cleared Levels, and marches over level tiles")
    void whereABrotherLands() {
        // Prepare
        put(PATHS_AND_LEVELS, of(0, 0), MAP_PIPE);
        put(PATHS_AND_LEVELS, of(1, 0), MAP_SPADE_PANEL);
        put(PATHS_AND_LEVELS, of(2, 0), MAP_FORTRESS);
        put(PATHS_AND_LEVELS, of(3, 0), MAP_TOAD_HOUSE);
        final WorldMapRun run = run();

        // Execute & Verify
        assertThat(run.brotherLandingOn(START)).isEqualTo(FORBIDDEN);
        assertThat(run.brotherLandingOn(of(0, 0))).isEqualTo(FORBIDDEN);
        assertThat(run.brotherLandingOn(of(1, 0))).isEqualTo(FORBIDDEN);
        assertThat(run.brotherLandingOn(of(-1, 0))).as("Off the map").isEqualTo(FORBIDDEN);
        assertThat(run.brotherLandingOn(of(2, 0))).isEqualTo(MARCH_OVER);
        assertThat(run.brotherLandingOn(of(3, 0))).isEqualTo(MARCH_OVER);
        assertThat(run.brotherLandingOn(LEVEL_CELL)).isEqualTo(MARCH_OVER);
        assertThat(run.brotherLandingOn(of(3, 2))).isEqualTo(STOP);
        assertThat(run.brotherLandingOn(of(6, 2))).as("Land").isEqualTo(STOP);
        run.enter(tileLevel);
        run.returnFromLevel(true, SHRUNK, MARIO);
        assertThat(run.brotherLandingOn(LEVEL_CELL)).as("Cleared").isEqualTo(FORBIDDEN);
    }

    @Test
    @DisplayName("A brother's Level is not entered with A on his cell, but on meeting him there")
    void aBrothersLevelIsEnteredByMeetingHim() {
        // Prepare
        final Level brotherLevel = npcLevelAt(START);
        levels.add(brotherLevel);
        npcs.add(npcAt(START, HAMMER_BRO));
        npcs.add(npcAt(of(6, 4), N_SPADE));

        // Execute
        final WorldMapRun run = run();

        // Verify
        assertThat(run.findLevelAt(START)).isEmpty();
        assertThat(run.blocksPassage(START)).isFalse();
        assertThat(run.findBrotherLevelMet()).contains(brotherLevel);
        assertThat(run.getStillNonPlayableCharacters()).extracting(npc -> npc.stamp().getEnemyType())
            .containsExactly(N_SPADE);
    }

    @Test
    @DisplayName("A Hammer Bro variant on a brother's cell runs its own scene and time for the brothers it is for")
    void aVariantRunsItsBattleForItsBrothers() {
        // Prepare
        final Level brotherLevel = npcLevelAt(START);
        final Level otherBrotherLevel = npcLevelAt(of(6, 4));
        final Level variantLevel = npcLevelAt(START).toBuilder()
            .id("variant")
            .levelSceneId("variant-scene")
            .time(200)
            .brotherLevelIds(List.of(brotherLevel.getId()))
            .build();
        levels.addAll(List.of(brotherLevel, otherBrotherLevel, variantLevel));
        npcs.add(npcAt(START, HAMMER_BRO_VARIANT));
        npcs.add(npcAt(START, HAMMER_BRO));
        npcs.add(npcAt(of(6, 4), HAMMER_BRO));

        // Execute
        final WorldMapRun run = run();

        // Verify
        assertThat(run.battleOf(brotherLevel)).isSameAs(variantLevel);
        assertThat(run.battleOf(otherBrotherLevel)).as("Not on the variant's cell").isSameAs(otherBrotherLevel);
        assertThat(run.battleOf(tileLevel)).as("Not a brother's").isSameAs(tileLevel);
        assertThat(run.findBrotherLevelMet()).as("The result is the brother's").contains(brotherLevel);
    }

    @Test
    @DisplayName("A variant is not drawn, not entered with A, does not stop the player and is no NPC to bounce off")
    void aVariantIsNeverSeen() {
        // Prepare
        final Coordinates variantCell = of(5, 2);
        levels.add(npcLevelAt(variantCell).toBuilder().id("variant").build());
        npcs.add(npcAt(variantCell, HAMMER_BRO_VARIANT));
        npcs.add(npcAt(of(6, 4), N_SPADE));

        // Execute
        final WorldMapRun run = run();

        // Verify
        assertThat(run.getStillNonPlayableCharacters()).extracting(npc -> npc.stamp().getEnemyType())
            .containsExactly(N_SPADE);
        assertThat(run.findLevelAt(variantCell)).isEmpty();
        assertThat(run.blocksPassage(variantCell)).isFalse();
    }
    @Test
    @DisplayName("A beaten brother leaves the map, and the others march")
    void aBeatenBrotherLeaves() {
        // Prepare
        final Level brotherLevel = npcLevelAt(START);
        levels.add(brotherLevel);
        npcs.add(npcAt(START, HAMMER_BRO));
        npcs.add(npcAt(of(6, 4), HAMMER_BRO));
        final WorldMapRun run = run();
        run.enter(brotherLevel);

        // Execute
        run.returnFromLevel(true, RACCOON, MARIO);

        // Verify
        assertThat(run.getPatrol().activeBrothers()).hasSize(1);
        assertThat(run.getLevelReturn()).map(WorldMapReturn::isTurnLost).contains(true);
        assertThat(run.findBrotherLevelMet()).isEmpty();
    }

    @Test
    @DisplayName("Losing to a brother skids the player back to the start when nothing was cleared")
    void losingToABrotherSkidsBack() {
        // Prepare
        final Level brotherLevel = npcLevelAt(LEVEL_CELL);
        levels.add(brotherLevel);
        npcs.add(npcAt(LEVEL_CELL, HAMMER_BRO));
        final WorldMapRun run = run();
        run.getWalk().tick(new WorldMapPad(Set.of(RIGHT), true), run);
        for (int tick = 1; tick < 16; tick++) {
            run.getWalk().tick(WorldMapPad.RELEASED, run);
        }
        final Coordinates metOn = run.getWalk().cell();
        run.enter(run.findBrotherLevelMet().orElseThrow());

        // Execute
        run.returnFromLevel(false, RACCOON, MARIO);
        tick(run, 32);

        // Verify
        assertThat(metOn).isEqualTo(LEVEL_CELL);
        assertThat(run.getWalk().cell()).isEqualTo(START);
        assertThat(run.getPatrol().getBrothers().getFirst().isDefeated()).isFalse();
    }

    @Test
    @DisplayName("Entering a Level stops the player where they are, even halfway through a step")
    void enteringStopsTheWalk() {
        // Prepare
        final WorldMapRun run = run();
        run.getWalk().tick(new WorldMapPad(Set.of(RIGHT), true), run);

        // Execute
        run.enter(tileLevel);

        // Verify
        assertThat(run.getWalk().isMoving()).isFalse();
    }

    @Test
    @DisplayName("Clearing a Toad House keeps the turn, so the brothers stay; a death always costs the turn")
    void whatCostsTheTurn() {
        // Prepare
        put(PATHS_AND_LEVELS, of(0, 0), MAP_TOAD_HOUSE);
        final Level toadHouse = Level.builder().id("toad").anchor(TILE).cell(of(0, 0)).levelSceneId("t").build();
        levels.add(toadHouse);
        npcs.add(npcAt(of(6, 4), HAMMER_BRO));
        final WorldMapRun run = run();

        // Execute & Verify
        run.enter(toadHouse);
        run.returnFromLevel(true, SHRUNK, MARIO);
        assertThat(run.getLevelReturn()).map(WorldMapReturn::isTurnLost).contains(false);
        run.enter(tileLevel);
        run.returnFromLevel(false, SHRUNK, MARIO);
        assertThat(run.getLevelReturn()).map(WorldMapReturn::isTurnLost).contains(true);
    }

    private void walkRight(final WorldMapRun run) {
        run.getWalk().tick(new WorldMapPad(Set.of(RIGHT), true), run);
        for (int tick = 1; tick < 16; tick++) {
            run.getWalk().tick(WorldMapPad.RELEASED, run);
        }
    }

    private WorldMapRun runWithASecondLevel() {
        put(PATHS_AND_LEVELS, of(6, 2), MAP_LEVEL);
        levels.add(tileLevel.toBuilder().id("second").cell(of(6, 2)).number(2).build());
        return run();
    }

    private void tick(final WorldMapRun run, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            run.tick(of(0, 0));
        }
    }

    private WorldMapRun run() {
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        when(mockTab.toWorldMap()).thenReturn(worldMap);
        when(mockTab.getLevels()).thenReturn(levels);
        when(mockTab.findStartTileCells()).thenReturn(List.of(START));
        return new WorldMapRun(mockTab, npcs);
    }

    private Level fortressOpening(final Coordinates lockCell) {
        put(PATHS_AND_LEVELS, lockCell, MAP_PATH);
        put(PATHS_AND_LEVELS, of(2, 4), MAP_FORTRESS, RED_TILE_COLOUR);
        final Level fortress = tileLevel.toBuilder()
            .id("fortress")
            .cell(of(2, 4))
            .lockCell(lockCell)
            .type(FORTRESS)
            .build();
        levels.add(fortress);
        return fortress;
    }

    private Level npcLevelAt(final Coordinates cell) {
        return Level.builder().id("npc-level-" + cell).anchor(NPC).cell(cell).levelSceneId("s").build();
    }

    private WorldMapNpc npcAt(final Coordinates cell, final EnemyType type) {
        final EnemyStamp stamp = EnemyStamp.builder()
            .id(type.name())
            .enemyType(type)
            .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).build()}})
            .renderingStarter(of(0, 0))
            .build();
        return new WorldMapNpc(stamp.placedAt(cell), stamp);
    }

    private void put(final WorldMapLayerType layerType, final Coordinates cell, final TileType type) {
        worldMap.getLayer(layerType).getTiles()[cell.y()][cell.x()] = Tile.builder()
            .id(1000 + type.ordinal())
            .type(type)
            .build();
    }

    private void put(
        final WorldMapLayerType layerType,
        final Coordinates cell,
        final TileType type,
        final Color colour
    ) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, colour.getRGB());
        worldMap.getLayer(layerType).getTiles()[cell.y()][cell.x()] = Tile.builder()
            .id(2000 + cell.y() * 100 + cell.x())
            .type(type)
            .argbData(pixels)
            .build();
    }

    private WorldMap blankMap(final int columns, final int rows) {
        final Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final Tile[][] tiles = new Tile[rows][columns];
            for (final Tile[] row : tiles) {
                Arrays.fill(row, NULL_TILE);
            }
            layers.put(type, WorldMapLayer.builder().type(type).visible(true).tiles(tiles).build());
        }
        return WorldMap.builder().dimensions(new WorldMapDimensions(columns, rows)).layers(layers).build();
    }
}
