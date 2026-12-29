package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.repository.EnemyRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.provider.TilesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.ENEMY;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

/**
 * Pins the enemy's domain/persistence mapping: an {@link EnemyStamp} carries resolved {@link Tile}s, an
 * {@link EnemyRecord} carries a flat row-major {@code int[]} of ids plus the grid's dimensions, and the
 * two convert both ways through a {@link TilesProvider} — the same asymmetry
 * {@code LevelSceneLayerConverter} handles for a level's layers.
 */
class EnemyConverterTest {
    private Map<Integer, Tile> tilesById;
    private EnemyConverter converter;

    @BeforeEach
    void prepare() {
        tilesById = new HashMap<>();
        // Ids deliberately start above 0: NULL_TILE's own id is 0, and the padding path looks tiles up by
        // that id, so a stub registered under 0 would masquerade as the fill tile.
        for (final int id : new int[] {1, 2, 3, 11, 12, 13}) {
            tilesById.put(id, Tile.builder().id(id).build());
        }
        // The converter only needs a tiles provider; EnemyService supplies TileService in production.
        converter = () -> tileId -> Optional.ofNullable(tilesById.get(tileId));
    }

    @Test
    @DisplayName("A stored stamp carries its type's context: a level scene enemy's and a map NPC's")
    void theRecordCarriesTheContext() {
        // Prepare
        final EnemyStamp goomba = stampOf("g", GOOMBA_NORMAL);
        final EnemyStamp hammerBro = stampOf("h", HAMMER_BRO);

        // Execute & Verify
        assertThat(converter.toEnemyRecord(goomba).getContext()).isEqualTo(LEVEL_SCENE);
        assertThat(converter.toEnemyRecord(hammerBro).getContext()).isEqualTo(WORLD_MAP);
    }

    @Test
    @DisplayName("Stored ids are resolved row-major into the enemy's grid of tiles")
    void resolvesStoredIdsIntoTheGrid() {
        // Prepare - a 2x3 grid stored flat
        final EnemyRecord record = record(2, 3, new int[] {1, 2, 3, 11, 12, 13}, 1, 0);

        // Execute
        final EnemyStamp enemy = converter.toEnemy(record);

        // Verify - shape comes from rows/columns, and each cell is the resolved tile
        assertThat(enemy.getRows()).isEqualTo(2);
        assertThat(enemy.getColumns()).isEqualTo(3);
        assertThat(enemy.tileAt(of(0, 0))).isSameAs(tilesById.get(1));
        assertThat(enemy.tileAt(of(2, 0))).isSameAs(tilesById.get(3));
        assertThat(enemy.tileAt(of(2, 1))).isSameAs(tilesById.get(13));
        assertThat(enemy.renderingStarterTileId()).isEqualTo(11);
        assertThat(enemy.isWellFormed()).isTrue();
    }

    @Test
    @DisplayName("A part whose tile is gone becomes NULL_TILE, so the grid never has gaps")
    void unknownIdsBecomeNullTile() {
        // Prepare - id 999 is not in the tiles collection
        final EnemyRecord record = record(1, 2, new int[] {1, 999}, 0, 0);

        // Execute
        final EnemyStamp enemy = converter.toEnemy(record);

        // Verify
        assertThat(enemy.tileAt(of(0, 0))).isSameAs(tilesById.get(1));
        assertThat(enemy.tileAt(of(1, 0))).as("missing part is filled, not null").isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("A record with fewer ids than cells is still resolved into a full grid")
    void shortIdRunIsPadded() {
        final EnemyStamp enemy = converter.toEnemy(record(2, 2, new int[] {1, 2}, 0, 0));

        assertThat(enemy.getRows()).isEqualTo(2);
        assertThat(enemy.getColumns()).isEqualTo(2);
        assertThat(enemy.tileAt(of(0, 1))).isSameAs(NULL_TILE);
        assertThat(enemy.tileAt(of(1, 1))).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("Converting a record up and back down preserves every field")
    void roundTripsFromRecord() {
        // Prepare
        final EnemyRecord original = record(2, 3, new int[] {1, 2, 3, 11, 12, 13}, 1, 0);
        original.setDescription("Angry Goomba");
        original.setUpdatedAt(1234L);
        original.setContext(LEVEL_SCENE);

        // Execute
        final EnemyRecord restored = converter.toEnemyRecord(converter.toEnemy(original));

        // Verify - rows/columns are re-derived from the grid, and the flat run is rebuilt in order
        assertThat(restored).isEqualTo(original);
        assertThat(restored.getTileIds()).containsExactly(1, 2, 3, 11, 12, 13);
        assertThat(restored.getRows()).isEqualTo(2);
        assertThat(restored.getColumns()).isEqualTo(3);
    }

    @Test
    @DisplayName("Custom data survives the stamp to record to stamp round trip")
    void roundTripsCustomData() {
        // Prepare
        final EnemyStamp original = converter.toEnemy(record(1, 1, new int[] {1}, 0, 0));
        original.setData(Map.of("speed", "fast", "colour", "red", ATTRIBUTE, 0));

        // Execute
        final EnemyRecord stored = converter.toEnemyRecord(original);
        final EnemyStamp restored = converter.toEnemy(stored);

        // Verify
        assertThat(stored.getData()).containsOnly(
            entry("speed", "fast"),
            entry("colour", "red"),
            entry(ATTRIBUTE, 0)
        );
        assertThat(restored.getData()).containsOnly(
            entry("speed", "fast"),
            entry("colour", "red"),
            entry(ATTRIBUTE, 0)
        );
        assertThat(restored.getData())
            .as("The stamp gets its own copy, not the document's map")
            .isNotSameAs(stored.getData());
    }

    @Test
    @DisplayName("A map NPC saved before custom data existed loads with empty data")
    void legacyRecordWithoutDataLoadsEmpty() {
        // Prepare - a document deserialized without a data field leaves it null
        final EnemyRecord legacy = record(1, 1, new int[] {1}, 0, 0);
        legacy.setEnemyType(HAMMER_BRO);
        legacy.setData(null);

        // Execute
        final EnemyStamp enemy = converter.toEnemy(legacy);

        // Verify
        assertThat(enemy.getData()).isNotNull().isEmpty();
        assertThat(converter.toEnemyRecord(enemy).getData()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("A level scene enemy stored without a color variant cannot be read")
    void aLevelSceneEnemyWithoutAVariantFails() {
        // Prepare
        final EnemyRecord record = record(1, 1, new int[] {1}, 0, 0);
        record.setData(new HashMap<>());

        // Execute & Verify
        assertThatThrownBy(() -> converter.toEnemy(record))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining(ATTRIBUTE);
    }

    @Test
    @DisplayName("A stored stamp's color variant is read from its data")
    void theColorVariantIsRead() {
        // Prepare
        final EnemyRecord record = record(1, 1, new int[] {1}, 0, 0);
        record.setData(new HashMap<>(Map.of(ATTRIBUTE, 7)));

        // Execute
        final EnemyStamp enemy = converter.toEnemy(record);

        // Verify
        assertThat(enemy.colorVariant()).isEqualTo(new ColorVariant(7));
        assertThat(enemy.colorVariantKey()).isEqualTo(new ColorVariantKey(ENEMY, GOOMBA_NORMAL.name()));
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private static EnemyRecord record(
        final int rows,
        final int columns,
        final int[] tileIds,
        final int starterRow,
        final int starterColumn
    ) {
        return EnemyRecord
            .builder()
            .id("enemy-1")
            .enemyType(GOOMBA_NORMAL)
            .rows(rows)
            .columns(columns)
            .tileIds(tileIds)
            .renderingStarter(of(starterColumn, starterRow))
            .data(new HashMap<>(Map.of(ATTRIBUTE, 0)))
            .build();
    }

    private EnemyStamp stampOf(final String id, final EnemyType type) {
        return EnemyStamp.builder()
            .id(id)
            .enemyType(type)
            .tiles(new Tile[][] {{tilesById.get(1)}})
            .renderingStarter(of(0, 0))
            .build();
    }
}
