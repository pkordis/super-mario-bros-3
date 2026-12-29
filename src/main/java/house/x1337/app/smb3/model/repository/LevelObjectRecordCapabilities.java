package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.game.sprite.LevelObjectPictures;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.model.ImageResource.fromData;
import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.LEVEL_OBJECT;

public sealed interface LevelObjectRecordCapabilities permits LevelObjectRecord {
    /**
     * Resolves this record's type string to its {@link LevelObjectType}, searching
     * {@link LevelObjectTypeSingleTiled} then {@link LevelObjectTypeMultiTiled}.
     *
     * <p>Empty for a tile that has not been classified yet ({@code type == null}) and for a type string
     * no longer present in either enum. Callers use this to decide <em>which world</em> a placement
     * belongs to before instantiating anything: a single-tiled type is a terrain cell the collision
     * grid owns, a multi-tiled one is a whole entity placed elsewhere (an enemy, spawned into the
     * active-object world).
     *
     * @return the resolved type, or empty if the record names none
     */
    default Optional<LevelObjectType> findLevelObjectType() {
        final String typeName = ((LevelObjectRecord) this).getType();
        if (typeName == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(LevelObjectTypeSingleTiled.valueOf(typeName));
        } catch (final IllegalArgumentException ignored) {
            // not a single-tiled type - try multi-tiled below
        }
        try {
            return Optional.of(LevelObjectTypeMultiTiled.valueOf(typeName));
        } catch (final IllegalArgumentException ignored) {
            // not a multi-tiled type either
            return Optional.empty();
        }
    }

    /** @throws IllegalStateException when the record has no color variant */
    default ColorVariant colorVariant() {
        final LevelObjectRecord record = (LevelObjectRecord) this;
        if (record.getColorVariant() == null) {
            throw new IllegalStateException("Level object #" + record.getId() + " has no " + ATTRIBUTE);
        }
        return new ColorVariant(record.getColorVariant());
    }

    /** @return the key of the record's type and data: records that differ in either may hold the same variant */
    default ColorVariantKey colorVariantKey() {
        final LevelObjectRecord record = (LevelObjectRecord) this;
        return new ColorVariantKey(LEVEL_OBJECT, record.getType(), record.getData());
    }

    /**
     * Configures {@code levelObject}, made from this record, with a copy of the record's data, adding the block type
     * of a block and the color variant of a typed record. The record's own data is left as it is.
     */
    default void configure(final LevelObject levelObject) {
        final LevelObjectRecord record = (LevelObjectRecord) this;
        final Map<String, Object> data = record.getData() == null ? new HashMap<>() : new HashMap<>(record.getData());
        if (levelObject instanceof Block) {
            data.put("blockType", record.getType());
        }
        if (record.getType() != null) {
            colorVariant().writeTo(data);
        }
        levelObject.configure(new LevelObjectData(data));
    }

    /**
     * Instantiates a fresh {@link LevelObject} for this record, drawn as the record's own tile. See
     * {@link #toLevelObject(GameEngine, Coordinates, Tile)}.
     */
    default LevelObject toLevelObject(
        final GameEngine gameEngine,
        final Coordinates offset
    ) {
        final LevelObjectRecord record = (LevelObjectRecord) this;
        final Tile ownTile = resolveLevelObjectType().isSingleTiled()
            ? getBean(TileService.class).findById(record.getId()).orElse(null)
            : null;
        return toLevelObject(gameEngine, offset, ownTile);
    }

    /**
     * Instantiates a fresh {@link LevelObject} for this record. A single-tiled object is drawn with its type's picture
     * in the record's color variant when it has one ({@link LevelObjectPictures}), else with the pixels of
     * {@code tile}, the tile in its cell. A multi-tiled one ignores it: its sprites come from its own assets.
     *
     * @throws IllegalArgumentException if the type string cannot be resolved to either enum.
     */
    default LevelObject toLevelObject(
        final GameEngine gameEngine,
        final Coordinates offset,
        final Tile tile
    ) {
        final LevelObjectType type = resolveLevelObjectType();
        return toLevelObject(gameEngine, offset, tile, type.isSingleTiled() ? colorVariant() : ColorVariant.DEFAULT);
    }

    /** As {@link #toLevelObject(GameEngine, Coordinates, Tile)}, with the picture of {@code variant}. */
    default LevelObject toLevelObject(
        final GameEngine gameEngine,
        final Coordinates offset,
        final Tile tile,
        final ColorVariant variant
    ) {
        final LevelObjectType type = resolveLevelObjectType();
        if (type.isSingleTiled()) {
            final ImageResource imageResource = pictureOf(type, variant)
                .orElseGet(() -> tile == null ? null : fromData(tile.getArgbData(), TILE_SIZE, TILE_SIZE));
            return getBean(type.getInstanceType(), gameEngine, imageResource, offset);
        }
        return getBean(type.getInstanceType(), gameEngine, offset);
    }

    private Optional<ImageResource> pictureOf(
        final LevelObjectType type,
        final ColorVariant variant
    ) {
        final LevelObjectPictures pictures = getBean(LevelObjectPictures.class);
        return pictures == null ? Optional.empty() : pictures.pictureOf(type, variant);
    }

    @NonNull
    private LevelObjectType resolveLevelObjectType() {
        return findLevelObjectType().orElseThrow(() -> new IllegalArgumentException(
            "Cannot resolve LevelObjectType for type=\"" + ((LevelObjectRecord) this).getType() + "\""
        ));
    }
}
