package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.SoundEffect.HAMMER_BRO_MOVEMENT;
import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.STOP;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.BONUSES;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.CLEAR_EFFECT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.LAST_WAIT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.LOCKS;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.MARCH;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.OVER;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.SKID_BACK;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_CLEAR_EFFECT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_MARCH;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * After a clear: 14 ticks of wait, the clear effect, a tick each for locks and bonuses, 14 more ticks, the march and a
 * last wait of 8, all with the player shown as a badge. After a death the skid back, then the march and the last wait.
 * Outside the march the brothers stand still and animate.
 */
class WorldMapReturnTest {
    private static final Coordinates HOME = of(4, 4);
    private static final Coordinates PLAYER = of(0, 0);

    private final Set<Coordinates> walkable = new HashSet<>();
    private final WorldMapPanelFlip flip = new WorldMapPanelFlip(
        Level.builder().id("level").anchor(TILE).cell(of(2, 2)).build(),
        new ClearedPanel(MARIO)
    );

    @Test
    @DisplayName("After a clear with a flip and the turn kept, each stage lasts its ticks: 52 in all")
    void theStagesAfterAClear() {
        // Prepare
        final WorldMapReturn levelReturn = new WorldMapReturn(true, false, flip, patrolOf(), null, null);

        // Execute
        final Map<Integer, WorldMapReturnStage> stages = stagesOver(levelReturn, 53);

        // Verify
        assertThat(firstTickOf(stages)).containsExactly(
            Map.entry(WAIT_BEFORE_THE_CLEAR_EFFECT, 1),
            Map.entry(CLEAR_EFFECT, 15),
            Map.entry(LOCKS, 28),
            Map.entry(BONUSES, 29),
            Map.entry(WAIT_BEFORE_THE_MARCH, 30),
            Map.entry(MARCH, 44),
            Map.entry(LAST_WAIT, 45),
            Map.entry(OVER, 53)
        );
    }

    @Test
    @DisplayName("The flip plays its sound on its first tick and is over on its 13th")
    void theFlipStage() {
        // Prepare
        final WorldMapReturn levelReturn = new WorldMapReturn(true, false, flip, patrolOf(), null, null);

        // Execute
        final Map<Integer, SoundEffect> sounds = soundsOver(levelReturn, 27);

        // Verify
        assertThat(sounds).containsExactly(Map.entry(15, INVENTORY_FLIP));
        assertThat(flip.isOver()).isTrue();
        assertThat(levelReturn.getStage()).isEqualTo(LOCKS);
    }

    @Test
    @DisplayName("A poof's sound comes on its first tick, and the locks follow it 25 ticks later")
    void thePoofStage() {
        // Prepare
        final WorldMapPoof poof = new WorldMapPoof(
            Level.builder().id("toad-house").anchor(TILE).cell(of(2, 2)).build(),
            new ClearedPanel(MARIO, ClearedPanelColour.ORANGE, false),
            false
        );
        final WorldMapReturn levelReturn = new WorldMapReturn(true, false, poof, patrolOf(), null, null);

        // Execute
        final Map<Integer, SoundEffect> sounds = soundsOver(levelReturn, 39);
        final WorldMapReturnStage stageOnTick39 = levelReturn.getStage();

        // Verify
        assertThat(sounds).containsExactly(Map.entry(15, TANOOKI));
        assertThat(poof.isOver()).isTrue();
        assertThat(stageOnTick39).isEqualTo(LOCKS);
    }

    @Test
    @DisplayName("With no clear effect its stage lasts one tick")
    void noClearEffect() {
        // Prepare
        final WorldMapReturn levelReturn = new WorldMapReturn(true, false, null, patrolOf(), null, null);

        // Execute
        final Map<Integer, WorldMapReturnStage> stages = stagesOver(levelReturn, 41);

        // Verify
        assertThat(firstTickOf(stages)).contains(Map.entry(LOCKS, 16), Map.entry(OVER, 41));
    }

    @Test
    @DisplayName("A lost turn marches the brothers for their leg, then the last wait runs, the badge shown throughout")
    void aMarchAfterAClear() {
        // Prepare
        walkable.addAll(List.of(of(4, 5), of(4, 3), of(3, 4), of(5, 4)));
        final WorldMapReturn levelReturn = new WorldMapReturn(true, true, null, patrolOf(HOME), null, null);

        // Execute
        final Map<Integer, WorldMapReturnStage> stages = stagesOver(levelReturn, 73);

        // Verify
        assertThat(firstTickOf(stages))
            .as("A two-cell leg of 32 ticks from tick 32")
            .contains(Map.entry(MARCH, 32), Map.entry(LAST_WAIT, 64), Map.entry(OVER, 72));
        assertThat(levelReturn.isUnderway()).isFalse();
    }

    @Test
    @DisplayName("The march plays its sound while the brothers march")
    void theMarchSound() {
        // Prepare
        walkable.addAll(List.of(of(4, 5), of(4, 3), of(3, 4), of(5, 4)));
        final WorldMapReturn levelReturn = new WorldMapReturn(true, true, null, patrolOf(HOME), null, null);

        // Execute
        final Map<Integer, SoundEffect> sounds = soundsOver(levelReturn, 72);

        // Verify
        assertThat(sounds.values()).isNotEmpty().allMatch(HAMMER_BRO_MOVEMENT::equals);
        assertThat(sounds.keySet()).allMatch(tick -> tick >= 32 && tick < 64);
    }

    @Test
    @DisplayName("Before the march the brothers stand on their cells and their frames still change every 8 ticks")
    void theBrothersAnimateInPlace() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        patrol.standOnTheCells();
        final WorldMapBrother brother = patrol.getBrothers().getFirst();
        final WorldMapReturn levelReturn = new WorldMapReturn(true, true, flip, patrol, null, null);

        // Execute & Verify
        tick(levelReturn, 7);
        assertThat(patrol.frameOf(brother)).isZero();
        tick(levelReturn, 1);
        assertThat(patrol.frameOf(brother)).isOne();
        tick(levelReturn, 30);
        assertThat(brother.getPixel()).as("No sway").isEqualTo(HOME.toTileSpriteSize());
    }

    @Test
    @DisplayName("After a death without a skid the sequence starts at the march and ends after the last wait")
    void afterADeathWithoutASkid() {
        // Prepare
        final WorldMapReturn levelReturn = new WorldMapReturn(false, true, null, patrolOf(), null, null);

        // Execute
        final Map<Integer, WorldMapReturnStage> stages = stagesOver(levelReturn, 10);

        // Verify
        assertThat(firstTickOf(stages)).containsExactly(
            Map.entry(MARCH, 1),
            Map.entry(LAST_WAIT, 2),
            Map.entry(OVER, 10)
        );
    }

    @Test
    @DisplayName("After a death the player skids back for 32 ticks, then the march and the last wait follow")
    void afterADeathTheSkidComesFirst() {
        // Prepare
        final Coordinates player = of(96, 32);
        final WorldMapSkid skid = new WorldMapSkid(player, of(32, 64));
        final WorldMapReturn levelReturn = new WorldMapReturn(false, true, null, patrolOf(), skid, null);

        // Execute
        final Map<Integer, WorldMapReturnStage> stages = stagesOver(levelReturn, 42);

        // Verify
        assertThat(firstTickOf(stages)).containsExactly(
            Map.entry(SKID_BACK, 1),
            Map.entry(MARCH, 33),
            Map.entry(LAST_WAIT, 34),
            Map.entry(OVER, 42)
        );
        assertThat(player).as("Landed on the target").isEqualTo(of(32, 64));
    }

    @Test
    @DisplayName("The skid lasts its 32 ticks, during which the march's and the clear's sounds are not asked for")
    void theSkidSpan() {
        // Prepare
        final WorldMapSkid skid = new WorldMapSkid(of(96, 32), of(32, 64));
        final WorldMapReturn levelReturn = new WorldMapReturn(false, true, null, patrolOf(), skid, null);

        // Execute
        final boolean skiddingAtTheStart = levelReturn.isSkidding();
        final Map<Integer, SoundEffect> sounds = soundsOver(levelReturn, 31);
        final boolean skiddingOnTick31 = levelReturn.isSkidding();
        tick(levelReturn, 1);

        // Verify
        assertThat(skiddingAtTheStart).isTrue();
        assertThat(sounds).isEmpty();
        assertThat(skiddingOnTick31).isTrue();
        assertThat(levelReturn.isSkidding()).isFalse();
    }
    @Test
    @DisplayName("The badge shows after the skid, never during it, and all through a clear's sequence")
    void theBadgeAfterTheSkid() {
        // Prepare
        final WorldMapSkid skid = new WorldMapSkid(of(96, 32), of(32, 64));
        final WorldMapReturn death = new WorldMapReturn(false, true, null, patrolOf(), skid, null);
        final WorldMapReturn clear = new WorldMapReturn(true, false, flip, patrolOf(), null, null);

        // Execute
        tick(death, 31);
        final boolean badgeDuringTheSkid = death.showsTheBadge();
        tick(death, 1);
        final boolean badgeAfterTheSkid = death.showsTheBadge();

        // Verify
        assertThat(badgeDuringTheSkid).isFalse();
        assertThat(badgeAfterTheSkid).isTrue();
        assertThat(clear.showsTheBadge()).isTrue();
    }
    private Map<Integer, WorldMapReturnStage> stagesOver(final WorldMapReturn levelReturn, final int ticks) {
        final Map<Integer, WorldMapReturnStage> stages = new TreeMap<>();
        for (int tick = 1; tick <= ticks; tick++) {
            stages.put(tick, levelReturn.getStage());
            levelReturn.tick(PLAYER);
        }
        return stages;
    }

    private Map<Integer, SoundEffect> soundsOver(final WorldMapReturn levelReturn, final int ticks) {
        final Map<Integer, SoundEffect> sounds = new TreeMap<>();
        for (int tick = 1; tick <= ticks; tick++) {
            final Optional<SoundEffect> sound = levelReturn.tick(PLAYER);
            final int at = tick;
            sound.ifPresent(effect -> sounds.put(at, effect));
        }
        return sounds;
    }

    private List<Map.Entry<WorldMapReturnStage, Integer>> firstTickOf(final Map<Integer, WorldMapReturnStage> stages) {
        final List<Map.Entry<WorldMapReturnStage, Integer>> firsts = new ArrayList<>();
        stages.forEach((tick, stage) -> {
            if (firsts.isEmpty() || firsts.getLast().getKey() != stage) {
                firsts.add(Map.entry(stage, tick));
            }
        });
        return firsts;
    }

    private void tick(final WorldMapReturn levelReturn, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            levelReturn.tick(PLAYER);
        }
    }

    private WorldMapPatrol patrolOf(final Coordinates... cells) {
        final List<WorldMapBrother> brothers = new ArrayList<>();
        for (final Coordinates cell : cells) {
            brothers.add(new WorldMapBrother(npcAt(cell), false));
        }
        final WorldMapPatrolGround ground = new WorldMapPatrolGround() {
            @Override
            public boolean isWalkable(final Coordinates cell) {
                return walkable.contains(cell);
            }

            @Override
            public BrotherLanding brotherLandingOn(final Coordinates cell) {
                return STOP;
            }
        };
        return new WorldMapPatrol(brothers, Set.of(), ground, new Random(1));
    }

    private WorldMapNpc npcAt(final Coordinates cell) {
        final EnemyStamp stamp = EnemyStamp.builder()
            .id("hammer")
            .enemyType(HAMMER_BRO)
            .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).build()}})
            .renderingStarter(of(0, 0))
            .build();
        return new WorldMapNpc(stamp.placedAt(cell), stamp);
    }
}
