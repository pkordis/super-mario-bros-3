package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.service.TileAmbiguity;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import lombok.RequiredArgsConstructor;

import java.awt.Component;
import java.util.Map;
import java.util.Optional;

/**
 * Settles which tile an import puts where its pixels match more than one stored tile: the author picks one per
 * pattern, in one window, and the import's cells get it. See kb/editor.md, "Copy as New Type".
 */
@Singleton
@RequiredArgsConstructor
public class ImportedTileChoice {
    private final TileWindows tileWindows;
    private final EnemyStampService enemyStampService;
    private final ObjectStampService objectStampService;

    /** @return {@code false} when the author cancelled, so the import goes no further */
    public boolean settle(
        final Component parent,
        final TileImportResult result
    ) {
        if (result.ambiguities().isEmpty()) {
            return true;
        }
        final Optional<Map<TileAmbiguity, Tile>> choices = tileWindows.chooseImportedTiles(
            parent,
            result.ambiguities(),
            this::labelOf
        );
        choices.ifPresent(chosen -> chosen.forEach(result::resolve));
        return choices.isPresent();
    }

    /** What the author sees a candidate as: the stamp standing for it, or its type, then its id and description. */
    String labelOf(final Tile tile) {
        final String description = tile.getDescription() == null || tile.getDescription().isBlank()
            ? ""
            : " " + tile.getDescription();
        return kindOf(tile) + " - #" + tile.getId() + description;
    }

    private String kindOf(final Tile tile) {
        if (tile.getReplacedByEnemyStampId() != null) {
            return enemyStampService.findById(tile.getReplacedByEnemyStampId())
                .map(stamp -> "Enemy: " + stamp.getEnemyType().getLabel())
                .orElse("Enemy");
        }
        if (tile.getReplacedByObjectStampId() != null) {
            return objectStampService.findById(tile.getReplacedByObjectStampId())
                .map(stamp -> "Object: " + stamp.getObjectType().getLabel())
                .orElse("Object");
        }
        return tile.getType() == null ? "(no type)" : tile.getType().getLabel();
    }
}
