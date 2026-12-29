package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.repository.EnemyRecord;
import house.x1337.app.smb3.util.extractor.TilesExtractor;

import java.util.HashMap;
import java.util.Map;

/**
 * Converts an enemy between its domain shape ({@link EnemyStamp}, holding resolved tiles) and its
 * stored shape ({@link EnemyRecord}, holding a flat {@code int[]} of tile ids plus the grid's
 * dimensions) — the enemy counterpart of {@link LevelSceneLayerConverter}.
 *
 * <p>The asymmetry is the same as a level layer's: flattening down needs nothing but the grid
 * ({@link TilesExtractor#extractTileIds}), while building up needs a {@code TilesProvider} to turn each
 * stored id back into a tile. That is why conversion lives here rather than as a method on either model,
 * and why the implementor — {@code EnemyService} — is the one that supplies the provider.
 */
public interface EnemyConverter extends TilesExtractor {
    /**
     * Rebuilds an enemy from its stored document, resolving every part id through the tiles provider. An
     * id the tiles collection no longer holds becomes {@code NULL_TILE} rather than {@code null}, so the
     * grid never has gaps — the same tolerance {@code toLevelSceneLayer} applies to a level's layers.
     *
     * @throws IllegalStateException when a level scene enemy has no color variant
     */
    default EnemyStamp toEnemy(final EnemyRecord record) {
        final EnemyStamp enemy = EnemyStamp.builder()
            .id(record.getId())
            .description(record.getDescription())
            .enemyType(record.getEnemyType())
            .tiles(toTileGrid(record.getTileIds(), record.getRows(), record.getColumns()))
            .renderingStarter(record.getRenderingStarter())
            .updatedAt(record.getUpdatedAt())
            .data(copyOf(record.getData()))
            .build();
        if (enemy.hasColorVariants()) {
            enemy.colorVariant();
        }
        return enemy;
    }

    /**
     * Flattens an enemy back into the document it is stored as. {@code rows} and {@code columns} are read
     * off the grid, which is the only place they exist on the domain model.
     */
    default EnemyRecord toEnemyRecord(final EnemyStamp enemy) {
        return EnemyRecord.builder()
            .id(enemy.getId())
            .description(enemy.getDescription())
            .enemyType(enemy.getEnemyType())
            .context(enemy.getEnemyType() == null ? null : enemy.getEnemyType().getContext())
            .rows(enemy.getRows())
            .columns(enemy.getColumns())
            .tileIds(extractTileIds(enemy.getTiles()))
            .renderingStarter(enemy.getRenderingStarter())
            .updatedAt(enemy.getUpdatedAt())
            .data(copyOf(enemy.getData()))
            .build();
    }

    /**
     * A mutable copy of a {@code data} map, with {@code null} read as empty. An enemy document saved
     * before the field existed has no {@code data}, and {@code @Builder.Default} does not apply on the
     * no-args deserialization path, so the stored side may be {@code null}.
     */
    private static Map<String, Object> copyOf(final Map<String, Object> data) {
        return data == null ? new HashMap<>() : new HashMap<>(data);
    }
}
