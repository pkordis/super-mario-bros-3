package house.x1337.app.smb3.ui.editor.level.variant;

import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;

/** A stamp a color variant is made from: an enemy, an object stamp, or a single-tiled level object and its tile. */
public sealed interface ColorVariantSource {
    String name();

    ColorVariantKey key();

    ColorVariant colorVariant();

    /** @return the stamp's parts by row and column */
    Tile[][] tiles();

    record EnemySource(EnemyStamp stamp) implements ColorVariantSource {
        @Override
        public String name() {
            return stamp.getName();
        }

        @Override
        public ColorVariantKey key() {
            return stamp.colorVariantKey();
        }

        @Override
        public ColorVariant colorVariant() {
            return stamp.colorVariant();
        }

        @Override
        public Tile[][] tiles() {
            return stamp.getTiles();
        }
    }

    record ObjectStampSource(ObjectStamp stamp) implements ColorVariantSource {
        @Override
        public String name() {
            return stamp.getName();
        }

        @Override
        public ColorVariantKey key() {
            return stamp.colorVariantKey();
        }

        @Override
        public ColorVariant colorVariant() {
            return stamp.colorVariant();
        }

        @Override
        public Tile[][] tiles() {
            return stamp.getTiles();
        }
    }

    record LevelObjectSource(LevelObjectRecord record, Tile tile) implements ColorVariantSource {
        @Override
        public String name() {
            final String type = record.findLevelObjectType().map(LevelObjectType::getLabel).orElse(record.getType());
            return record.getDescription() == null ? type : type + " - " + record.getDescription();
        }

        @Override
        public ColorVariantKey key() {
            return record.colorVariantKey();
        }

        @Override
        public ColorVariant colorVariant() {
            return record.colorVariant();
        }

        @Override
        public Tile[][] tiles() {
            return new Tile[][] {{tile}};
        }
    }
}
