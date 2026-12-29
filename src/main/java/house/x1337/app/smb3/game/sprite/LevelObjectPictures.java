package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;

/**
 * The pictures of the level objects that have an extracted sprite ({@code LevelObjectTypeSingleTiled.picture}), in
 * each color variant. In the game a tile standing for one of them is drawn with the picture of its record's variant,
 * whatever the tile's own pixels. See kb/color-variants.md.
 */
@Singleton
@RequiredArgsConstructor
public class LevelObjectPictures {
    private final LevelObjectService levelObjectService;
    private final ColorVariantSprites colorVariantSprites;

    /** @return the type's picture in {@code variant}; empty for a type with no picture */
    public Optional<ImageResource> pictureOf(
        final LevelObjectType type,
        final ColorVariant variant
    ) {
        return type instanceof final LevelObjectTypeSingleTiled singleTiled && singleTiled.getPicture() != null
            ? Optional.of(colorVariantSprites.pictureOf(type.getLabel(), singleTiled.getPicture(), variant))
            : Optional.empty();
    }

    /** @return the tile-sized pixels to draw the tile with, when the tile stands for a level object with a picture */
    public Optional<int[]> pixelsFor(final Tile tile) {
        if (tile == null || tile.getType() != OBJECT_INTERACTIVE_SINGLE) {
            return Optional.empty();
        }
        return levelObjectService.findByTile(tile).flatMap(this::pictureOf).map(this::tileSized);
    }

    private Optional<ImageResource> pictureOf(final LevelObjectRecord record) {
        return record.findLevelObjectType().flatMap(type -> pictureOf(type, record.colorVariant()));
    }

    /** A picture smaller than a tile, such as the Super Leaf, stands on the tile's bottom edge, centred. */
    private int[] tileSized(final ImageResource picture) {
        final int width = picture.getDimensions().width();
        final int height = picture.getDimensions().height();
        final int[] pixels = picture.getRgbData();
        if (width == TILE_SPRITE_SIZE && height == TILE_SPRITE_SIZE) {
            return pixels;
        }
        final int[] tile = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        final int left = (TILE_SPRITE_SIZE - width) / 2;
        final int top = TILE_SPRITE_SIZE - height;
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                tile[(top + row) * TILE_SPRITE_SIZE + left + column] = pixels[row * width + column];
            }
        }
        return tile;
    }
}
