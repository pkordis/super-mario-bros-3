package house.x1337.app.smb3.model.game.levelobject;

import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.model.ui.tile.Tile;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_CABLE_BOUND;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_FREE_FALL;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.OBJECT_STAMP;

/** An {@link ObjectStamp}'s behavior: its shape, where a placement of it lies, and whether it can be used. */
public sealed interface ObjectStampCapabilities permits ObjectStamp {
    /** @throws IllegalStateException when the stamp's data has no color variant */
    default ColorVariant colorVariant() {
        final ObjectStamp stamp = (ObjectStamp) this;
        return new LevelObjectData(stamp.getData()).colorVariantOf("Object " + stamp.getName());
    }

    default ColorVariantKey colorVariantKey() {
        final LevelObjectTypeMultiTiled type = ((ObjectStamp) this).getObjectType();
        return new ColorVariantKey(OBJECT_STAMP, type == null ? null : type.name());
    }
    default int getRows() {
        final Tile[][] tiles = ((ObjectStamp) this).getTiles();
        return tiles == null ? 0 : tiles.length;
    }

    default int getColumns() {
        final Tile[][] tiles = ((ObjectStamp) this).getTiles();
        return (tiles == null || tiles.length == 0 || tiles[0] == null) ? 0 : tiles[0].length;
    }

    default boolean isFreeFallingWoodenPlatform() {
        return ((ObjectStamp) this).getObjectType() == WOODEN_PLATFORM_FREE_FALL;
    }

    default boolean isCableBoundWoodenPlatform() {
        return ((ObjectStamp) this).getObjectType() == WOODEN_PLATFORM_CABLE_BOUND;
    }

    /** The stamp placed with its rendering starter part on {@code rendererCell}, with no behavior. */
    default ObjectPlacement placedAt(final Coordinates rendererCell) {
        return new ObjectPlacement(((ObjectStamp) this).getId(), rendererCell.x(), rendererCell.y(), null);
    }

    /** The cells {@code placement} of this stamp covers: its whole grid, empty parts included. */
    default MultiTileArea cellsOf(final ObjectPlacement placement) {
        final Coordinates renderingStarter = ((ObjectStamp) this).getRenderingStarter();
        return new MultiTileArea(
            placement.column() - renderingStarter.x(),
            placement.row() - renderingStarter.y(),
            getColumns(),
            getRows()
        );
    }

    /**
     * Whether this stamp can be drawn and placed: a neutral type, a non-empty rectangular grid of parts the type
     * allows, and its rendering starter inside it. Stamps are read back from a database and may be unusable.
     */
    default boolean isWellFormed() {
        final ObjectStamp stamp = (ObjectStamp) this;
        if (stamp.getObjectType() == null || getRows() == 0 || getColumns() == 0) {
            return false;
        }
        for (final Tile[] row : stamp.getTiles()) {
            if (row == null || row.length != getColumns()) {
                return false;
            }
        }
        final Coordinates renderingStarter = stamp.getRenderingStarter();
        return stamp.getObjectType().isNeutral()
            && stamp.getObjectType().fitsStampOf(getRows(), getColumns())
            && renderingStarter != null
            && renderingStarter.y() >= 0
            && renderingStarter.y() < getRows()
            && renderingStarter.x() >= 0
            && renderingStarter.x() < getColumns();
    }

    /** What the author called this object, falling back to its type. */
    default String getName() {
        final ObjectStamp stamp = (ObjectStamp) this;
        final String description = stamp.getDescription();
        if (description != null && !description.isBlank()) {
            return description;
        }
        return stamp.getObjectType().getLabel();
    }
}
