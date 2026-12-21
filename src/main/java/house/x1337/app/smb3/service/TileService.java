package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.TileRepository;
import house.x1337.app.smb3.util.provider.TilesProvider;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static java.lang.Math.max;
import static java.util.Comparator.comparing;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class TileService implements TilesProvider {
    private static final int TILE_ID_POOL_START = 1000;

    private final Map<Integer, Tile> tileCache = new HashMap<>();
    private final Map<TileFingerprint, Tile> tilesByFingerprint = new HashMap<>();
    private final Set<Integer> unresolvableTileIds = ConcurrentHashMap.newKeySet();
    private final TileRepository tileRepository;

    private int nextTileId = TILE_ID_POOL_START;

    @PostConstruct
    public void initCache() {
        tileRepository
            .findAll()
            .forEach(record -> {
                final Tile tile = record.toTile();
                tileCache.put(tile.getId(), tile);
                remember(tile);
                nextTileId = max(nextTileId, tile.getId() + 1);
            });
        log.info("Tile cache initialised with {} entries.", tileCache.size());
    }

    public TileImportResult importFromImage(final BufferedImage image, final GameContext context) {
        final int s = TILE_SPRITE_SIZE;
        assertTileGridMultiples(image);

        final int cols = image.getWidth() / s;
        final int rows = image.getHeight() / s;
        final Tile[][] grid = new Tile[rows][cols];
        final List<Tile> newTiles = new ArrayList<>();

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                final int[] pixels = image.getRGB(col * s, row * s, s, s, null, 0, s);
                final String sha256 = calculateSha256(pixels);

                final Tile existing = tilesByFingerprint.get(new TileFingerprint(context, sha256));
                if (existing != null) {
                    final Tile standIn = findReplacement(existing).orElse(existing);
                    grid[row][col] = findMergeTarget(standIn).orElse(standIn);
                } else {
                    final Tile tile = fromPixels(sha256, pixels, context);
                    tileRepository.insert(tile.toRecord());
                    tileCache.put(tile.getId(), tile);
                    remember(tile);
                    newTiles.add(tile);
                    grid[row][col] = tile;
                    log.debug("Inserted new tile: id={}, sha256={}", tile.getId(), sha256);
                }
            }
        }

        log.info("Import complete: {}x{} tiles ({} new).", cols, rows, newTiles.size());
        return new TileImportResult(grid, rows, cols, Collections.unmodifiableList(newTiles));
    }

    public void assertTileGridMultiples(final BufferedImage image) {
        final int s = TILE_SPRITE_SIZE;
        final int w = image.getWidth();
        final int h = image.getHeight();

        if (w == 0 || h == 0 || w % s != 0 || h % s != 0) {
            throw new IllegalArgumentException(
                "Image dimensions (" + w + "x" + h + ") are not multiples of " + s + "x" + s + ".\n" +
                    "Each tile must be exactly " + s + "x" + s + " pixels."
            );
        }
    }

    public void assertSingleTile(final BufferedImage image) {
        final int s = TILE_SPRITE_SIZE;
        if (image.getWidth() != s || image.getHeight() != s) {
            throw new IllegalArgumentException(
                "Image dimensions (" + image.getWidth() + "x" + image.getHeight() + ") are not " + s + "x" + s
                    + ".\nA map NPC is a single tile of exactly " + s + "x" + s + " pixels."
            );
        }
    }

    public int[] createEnemyPartTiles(
        final List<int[]> partPixels,
        final String description,
        final GameContext context
    ) {
        final int[] tileIds = new int[partPixels.size()];
        for (int index = 0; index < tileIds.length; index++) {
            final int[] pixels = partPixels.get(index);
            final Tile existing = tilesByFingerprint.get(new TileFingerprint(context, calculateSha256(pixels)));
            if (existing == null) {
                tileIds[index] = createCustomTile(ENEMY_PART, description, pixels, pixels, context).getId();
                continue;
            }
            tileIds[index] = existing.getId();
            if (existing.getType() == null) {
                // An unclassified tile from an earlier import: this is what it turned out to be.
                existing.setType(ENEMY_PART);
                existing.setArgbData(pixels);
                updateTile(existing);
            } else {
                log.debug(
                    "Reusing already classified tile id={} (type={}) as an enemy part.",
                    existing.getId(),
                    existing.getType()
                );
            }
        }
        return tileIds;
    }

    public Optional<Tile> findById(final int id) {
        final Tile cached = tileCache.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }
        // Every empty cell is NULL_TILE, which has no record, and unclassified ids never resolve either. Remembering
        // those spares a database round trip per cell when a scene is loaded.
        if (id == NULL_TILE.getId() || unresolvableTileIds.contains(id)) {
            return Optional.empty();
        }
        final TileRecord tileRecord = tileRepository.findById(id).orElse(null);
        if (tileRecord == null || tileRecord.getType() == null || tileRecord.getType().getCategory() == VIRTUAL) {
            unresolvableTileIds.add(id);
            return Optional.empty();
        }
        final Tile tile = tileRecord.toTile();
        tileCache.put(id, tile);
        return Optional.of(tile);
    }

    public List<Tile> getClassifiedTiles(final GameContext context) {
        return tileCache
            .values()
            .stream()
            .filter(t -> t.getContext() == context)
            .filter(t -> t.getType() != null && !t.isVirtual() && t.getType() != ENEMY_PART)
            .filter(t -> findMergeTarget(t).isEmpty() && findReplacement(t).isEmpty() && !t.isReplacedByAStamp())
            .sorted(comparing(Tile::getType).thenComparing(Tile::getId))
            .toList();
    }

    /**
     * The tile {@code tile} was merged into: linking a tile to another tile's object replaces it with that tile
     * everywhere, and the link is kept so a later import of the same pixels gets that tile too.
     *
     * @return the tile of the object {@code tile} is linked to, when it is another tile of the same context
     */
    public Optional<Tile> findMergeTarget(final Tile tile) {
        final Integer linkedId = tile.getLevelObjectId();
        if (linkedId == null || linkedId == tile.getId()) {
            return Optional.empty();
        }
        return Optional
            .ofNullable(tileCache.get(linkedId))
            .filter(target -> target.getContext() == tile.getContext());
    }

    /**
     * The tile that stands for {@code tile} since it was replaced: the end of its chain of replacements, each replaced
     * tile naming the one that replaced it, within its context.
     *
     * @return empty when {@code tile} was never replaced
     */
    public Optional<Tile> findReplacement(final Tile tile) {
        final Set<Integer> visited = new HashSet<>();
        Tile current = tile;
        while (current.getReplacedByTileId() != null && visited.add(current.getId())) {
            final Tile next = tileCache.get(current.getReplacedByTileId());
            if (next == null || next.getContext() != tile.getContext()) {
                break;
            }
            current = next;
        }
        return current == tile ? Optional.empty() : Optional.of(current);
    }

    /** Records that {@code target} replaces {@code source} from now on: in the palettes and in later imports. */
    public void markReplaced(
        final Tile source,
        final Tile target
    ) {
        source.setReplacedByTileId(target.getId());
        tileRepository.updateReplacedBy(source.getId(), target.getId());
        tileCache.put(source.getId(), source);
        log.info("Tile {} is replaced by tile {}.", source.getId(), target.getId());
    }

    /**
     * Records that the enemy or object stamp made from {@code tile} stands for it from now on: the tile leaves the
     * palettes, and a later import places the stamp wherever its pixels are. Exactly one of the ids is set.
     */
    public void markReplacedByStamp(
        final Tile tile,
        final String enemyStampId,
        final String objectStampId
    ) {
        tile.setReplacedByEnemyStampId(enemyStampId);
        tile.setReplacedByObjectStampId(objectStampId);
        tileRepository.updateReplacedByStamp(tile.getId(), enemyStampId, objectStampId);
        tileCache.put(tile.getId(), tile);
        log.info("Tile {} is replaced by stamp {}.", tile.getId(), enemyStampId != null ? enemyStampId : objectStampId);
    }

    public List<Tile> getUnresolvedTiles() {
        return tileCache
            .values()
            .stream()
            .filter(Tile::isUnresolved)
            .sorted(comparing(Tile::getId))
            .toList();
    }

    public List<Tile> getTilesLinkedTo(final int levelObjectId) {
        return tileCache
            .values()
            .stream()
            .filter(tile -> tile.getLevelObjectId() != null && tile.getLevelObjectId() == levelObjectId)
            .sorted(comparing(Tile::getId))
            .toList();
    }

    public List<Tile> getInteractiveSingleTiles() {
        return tileCache
            .values()
            .stream()
            .filter(t -> t.getContext() == LEVEL_SCENE && t.getType() == OBJECT_INTERACTIVE_SINGLE)
            .sorted(comparing(Tile::getId))
            .toList();
    }

    public void updateTile(final Tile tile) {
        tileRepository.updateMetadata(
            tile.getId(),
            tile.getType(),
            tile.getDescription(),
            tile.getArgbData(),
            tile.getLevelObjectId()
        );
        tileCache.put(tile.getId(), tile);
        remember(tile);
        log.debug(
            "Updated tile metadata (type={}, description={}): {}",
            tile.getType(),
            tile.getDescription(),
            tile.getId()
        );
    }

    /**
     * Gives {@code target} the pixels and sha256 of {@code source}, then deletes {@code source}. A later import of
     * {@code source}'s pixels gets {@code target}; one of {@code target}'s old pixels gets a new tile.
     *
     * @param argbData the pixels {@code target} is drawn with from now on
     */
    public void replacePixels(
        final Tile target,
        final Tile source,
        final int[] argbData
    ) {
        tileRepository.delete(source.getId());
        tileCache.remove(source.getId());
        forget(source);
        forget(target);
        target.setSha256(source.getSha256());
        target.setOriginalArgbData(source.getOriginalArgbData());
        target.setArgbData(argbData);
        tileRepository.updatePixels(
            target.getId(),
            target.getSha256(),
            target.getOriginalArgbData(),
            target.getArgbData()
        );
        tileCache.put(target.getId(), target);
        remember(target);
        log.info("Tile {} took the pixels of tile {}, which was deleted.", target.getId(), source.getId());
    }

    public TileRecord createCustomTile(
        final TileType type,
        final String description,
        final int[] originalArgbData,
        final int[] editedArgbData
    ) {
        return createCustomTile(type, description, originalArgbData, editedArgbData, LEVEL_SCENE);
    }

    public TileRecord createCustomTile(
        final TileType type,
        final String description,
        final int[] originalArgbData,
        final int[] editedArgbData,
        final GameContext context
    ) {
        final String sha256 = calculateSha256(originalArgbData);
        final TileRecord record = TileRecord.builder()
            .id(nextTileId++)
            .sha256(sha256)
            .context(context)
            .type(type)
            .description(description)
            .originalArgbData(originalArgbData)
            .argbData(editedArgbData)
            .build();
        tileRepository.insert(record);

        final Tile tile = record.toTile();
        tileCache.put(tile.getId(), tile);
        remember(tile);

        log.info("Created custom tile: id={}, type={}, sha256={}", record.getId(), type, sha256);

        return record;
    }

    private Tile fromPixels(final String sha256, final int[] argbPixels, final GameContext context) {
        return Tile.builder()
            .id(nextTileId++)
            .sha256(sha256)
            .context(context)
            .originalArgbData(argbPixels)
            .build();
    }

    private void remember(final Tile tile) {
        if (tile.getSha256() != null) {
            tilesByFingerprint.put(new TileFingerprint(tile.getContext(), tile.getSha256()), tile);
        }
    }

    private void forget(final Tile tile) {
        if (tile.getSha256() != null) {
            tilesByFingerprint.remove(new TileFingerprint(tile.getContext(), tile.getSha256()), tile);
        }
    }

    private String calculateSha256(final int[] argbPixels) {
        final MessageDigest messageDigest;
        try {
            messageDigest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 digest is not available.", exception);
        }

        final ByteBuffer byteBuffer = ByteBuffer.allocate(argbPixels.length * Integer.BYTES);
        for (final int pixel : argbPixels) {
            byteBuffer.putInt(pixel);
        }

        return HexFormat.of().formatHex(messageDigest.digest(byteBuffer.array()));
    }

    private record TileFingerprint(GameContext context, String sha256) {
    }
}
