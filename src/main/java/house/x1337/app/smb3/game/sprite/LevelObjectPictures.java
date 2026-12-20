package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.converter.ImageResourceConverter;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;

/**
 * The pictures of the level objects that have an extracted sprite ({@code LevelObjectTypeSingleTiled.picture}), in
 * the default and the fortress colors. In the game a tile standing for one of them is drawn with that picture,
 * whatever the tile's own pixels; the editor shows the tile's stamp, in the picture's fortress colors in a fortress
 * scene. See kb/fortress.md, "The fortress sprites".
 */
@Singleton
@RequiredArgsConstructor
public class LevelObjectPictures {
    private final LevelObjectService levelObjectService;
    private final ImageResourceConverter imageResourceConverter = new ImageResourceConverter();
    private final Map<String, ImageResource> pictures = new ConcurrentHashMap<>();

    /** @return the type's picture, handing out its fortress version while the fortress sprite set is in use */
    public Optional<ImageResource> pictureOf(final LevelObjectType type) {
        return type instanceof final LevelObjectTypeSingleTiled singleTiled && singleTiled.getPicture() != null
            ? Optional.of(pictures.computeIfAbsent(singleTiled.getPicture(), imageResourceConverter::convert))
            : Optional.empty();
    }

    /**
     * @param fortress whether to give the fortress colours, where the picture has them
     * @return the tile-sized pixels to draw the tile with, when the tile stands for a level object with a picture
     */
    public Optional<int[]> pixelsFor(
        final Tile tile,
        final boolean fortress
    ) {
        if (tile == null || tile.getType() != OBJECT_INTERACTIVE_SINGLE) {
            return Optional.empty();
        }
        return levelObjectService.findByTile(tile)
            .flatMap(LevelObjectRecord::findLevelObjectType)
            .flatMap(this::pictureOf)
            .map(picture -> fortress && picture.getFortressVersion() != null ? picture.getFortressVersion() : picture)
            .map(this::tileSized);
    }

    /**
     * @return the tile's own pixels in the fortress colours of the level object it stands for: every colour its
     *     type's picture changes in the fortress is changed the same way, the rest stays. Empty for a tile standing for
     *     no level object with a fortress picture
     */
    public Optional<int[]> inFortressColours(final Tile tile) {
        final int[] pixels = tile == null ? null : tile.getDisplayArgbData();
        if (pixels == null || tile.getType() != OBJECT_INTERACTIVE_SINGLE) {
            return Optional.empty();
        }
        return levelObjectService.findByTile(tile)
            .flatMap(LevelObjectRecord::findLevelObjectType)
            .flatMap(this::pictureOf)
            .filter(picture -> picture.getFortressVersion() != null)
            .map(picture -> recolour(pixels, fortressColours(picture)));
    }

    private Map<Integer, Integer> fortressColours(final ImageResource picture) {
        final int[] plain = picture.defaultRgbData();
        final int[] fortress = picture.getFortressVersion().defaultRgbData();
        final Map<Integer, Integer> colours = new HashMap<>();
        for (int index = 0; index < plain.length; index++) {
            if (plain[index] != fortress[index]) {
                colours.putIfAbsent(plain[index], fortress[index]);
            }
        }
        return colours;
    }

    private int[] recolour(
        final int[] pixels,
        final Map<Integer, Integer> colours
    ) {
        final int[] recoloured = pixels.clone();
        for (int index = 0; index < recoloured.length; index++) {
            recoloured[index] = colours.getOrDefault(recoloured[index], recoloured[index]);
        }
        return recoloured;
    }

    /** A picture smaller than a tile, such as the Super Leaf, stands on the tile's bottom edge, centred. */
    private int[] tileSized(final ImageResource picture) {
        final int width = picture.getDimensions().width();
        final int height = picture.getDimensions().height();
        final int[] pixels = picture.defaultRgbData();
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
