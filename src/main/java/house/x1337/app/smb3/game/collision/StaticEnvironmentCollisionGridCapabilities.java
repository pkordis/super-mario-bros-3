package house.x1337.app.smb3.game.collision;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.scene.LevelSceneCapabilities.ConsolidatedLayers;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimator;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.CeilingRampLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.OneWayPlatformLevelObject;
import house.x1337.app.smb3.game.object.level.RampLevelObject;
import house.x1337.app.smb3.game.object.level.SolidLevelObject;
import house.x1337.app.smb3.game.object.level.lava.LavaLevelObject;
import house.x1337.app.smb3.game.object.level.water.WaterLevelObject;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.TileType.Category.COLLIDING;
import static house.x1337.app.smb3.enumeration.TileType.Category.ONE_WAY_PLATFORM;
import static house.x1337.app.smb3.enumeration.TileType.LAVA;
import static house.x1337.app.smb3.enumeration.TileType.NULL;
import static house.x1337.app.smb3.enumeration.TileType.WATER;
import static house.x1337.app.smb3.model.game.Coordinates.of;

public interface StaticEnvironmentCollisionGridCapabilities {
    /**
     * Builds the scene's <b>static terrain</b>: the tile-aligned solids and tile-bound interactive
     * objects the player is resolved against.
     *
     * <p>Two things are deliberately outside it. The
     * {@link house.x1337.app.smb3.enumeration.LevelSceneLayerType#NON_PLAYABLE_CHARACTERS} layer is not
     * consolidated at all — it holds actors, not terrain, and letting it take part would also let a
     * character painted over a block cell hide that block from collision. And a cell whose record names
     * a <em>multi-tiled</em> type is left as a plain tile, because such a type is a whole entity rather
     * than a cell: enemies are placed into the active-object world instead (see
     * {@code ActiveObjectGrid#spawnPlacedEnemies}). Nothing here knows what an enemy is.
     */
    default StaticEnvironmentCollisionGrid toCollisionGrid(final GameEngine gameEngine) {
        final LevelScene levelScene = (LevelScene) this;
        final int rows = levelScene.getDimensions().rows();
        final int columns = levelScene.getDimensions().columns();
        final LevelSceneDimensions dimensions = new LevelSceneDimensions(columns, rows);
        // One pass over the terrain layers, keeping both what each cell shows and what it falls back to
        // when that tile is retired. The fallback is per cell - whatever sits below that cell's own winning
        // layer - so a brick painted into the static environment falls back to the sky behind it rather
        // than to another copy of itself.
        final ConsolidatedLayers consolidated = levelScene.consolidateBelow(NON_PLAYABLE_CHARACTERS);
        final Tile[][] tiles = consolidated.surface();
        final Tile[][] underlayTiles = consolidated.underlay();

        // Collect all non-NULL_TILE tiles so we can bulk-fetch their records. Both views contribute: a tile
        // covered by another appears only in the underlay.
        final Map<Integer, Tile> nonNullTiles = new HashMap<>();
        for (final Tile[][] view : new Tile[][][] {tiles, underlayTiles}) {
            for (final Tile[] row : view) {
                for (final Tile tile : row) {
                    if (tile != NULL_TILE) {
                        nonNullTiles.put(tile.getId(), tile);
                    }
                }
            }
        }

        final LevelObjectService levelObjectService = getBean(LevelObjectService.class);
        final Map<Integer, LevelObjectRecord> recordsById = levelObjectService.findAllByTiles(nonNullTiles.values());

        final LevelObject[][] objects = toLevelObjects(gameEngine, tiles, dimensions, recordsById);
        final LevelObject[][] underlayObjects = toLevelObjects(gameEngine, underlayTiles, dimensions, recordsById);

        // Each Animatable object registers itself with its own animator singleton.
        // No type checks here - adding new animated object types costs zero lines.
        // Only the surface view registers: an underlay object is a stand-in that may never be exposed, and
        // registering it would have its animator paint over the tile that currently covers it.
        final Animator.Registry animatorRegistry = getBean(Animator.Registry.class);
        animatorRegistry.resetAll(LevelSceneObjectAnimator.class);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                if (objects[row][col] instanceof final AnimatableLevelObject animatableLevelObject
                    && !animatableLevelObject.isHidden()) {
                    final LevelSceneObjectAnimator<AnimatableLevelObject> animator = animatorRegistry
                        .findSuitableLevelSceneObjectAnimator(animatableLevelObject.getType());
                    animator.add(animatableLevelObject);
                }
            }
        }

        // The P-Switch window outlives the grid: a run carried through a pipe keeps it open, and only a run that
        // starts over closes it (GameEngine.buildLevel).
        final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);

        final StaticEnvironmentCollisionGrid collisionGrid = getBean(
            StaticEnvironmentCollisionGrid.class,
            gameEngine,
            powerSwitchTimeWindow
        );
        collisionGrid.setObjects(objects);
        collisionGrid.setUnderlayObjects(underlayObjects);
        collisionGrid.setSurfaceLayers(consolidated.surfaceLayers());
        collisionGrid.setUnderlayLayers(consolidated.underlayLayers());
        collisionGrid.setDimensions(dimensions);
        return collisionGrid;
    }

    /**
     * Turns one consolidated tile view into its collision objects. A cell becomes an interactive object
     * only when its record names a <b>single-tiled</b> type — that is what a tile-bound object is. Cells
     * with no tile, no record, or a multi-tiled record fall back to the tile's own type: deadly lava for lava, a ramp
     * for a ramp type, a ceiling ramp for a ceiling ramp type, a jump-through platform for a {@code ONE_WAY_PLATFORM}
     * type, solid for other {@code COLLIDING} types, {@code EMPTY_LEVEL_OBJECT} otherwise.
     */
    private LevelObject[][] toLevelObjects(
        final GameEngine gameEngine,
        final Tile[][] tiles,
        final LevelSceneDimensions dimensions,
        final Map<Integer, LevelObjectRecord> recordsById
    ) {
        final LevelObject[][] objects = new LevelObject[dimensions.rows()][dimensions.columns()];
        for (final LevelObject[] row : objects) {
            Arrays.fill(row, EMPTY_LEVEL_OBJECT);
        }

        for (int row = 0; row < dimensions.rows(); row++) {
            for (int col = 0; col < dimensions.columns(); col++) {
                final Tile tile = tiles[row][col];
                final TileType tileType = tile.getType();
                if (tileType == null || tileType == NULL) {
                    continue; // already filled with EMPTY_LEVEL_OBJECT
                }

                final LevelObjectRecord record = recordsById.get(tile.getId());
                final Optional<LevelObjectType> levelObjectType = record == null
                    ? Optional.empty()
                    : record.findLevelObjectType();
                if (levelObjectType.isEmpty() || levelObjectType.get().isMultiTiled()) {
                    final TileType.Category category = tile.getType().getCategory();
                    final Optional<RampProfile> slopeProfile = tileType.findRampProfile();
                    if (tileType == LAVA) {
                        final boolean surface = row == 0 || tiles[row - 1][col].getType() != LAVA;
                        objects[row][col] = new LavaLevelObject(gameEngine, of(col, row), surface);
                    } else if (tileType == WATER) {
                        objects[row][col] = new WaterLevelObject(gameEngine, of(col, row));
                    } else if (slopeProfile.isPresent()) {
                        if (tileType.isCeilingRamp()) {
                            objects[row][col] = new CeilingRampLevelObject(
                                gameEngine,
                                of(col, row),
                                slopeProfile.get()
                            );
                        } else {
                            objects[row][col] = new RampLevelObject(gameEngine, of(col, row), slopeProfile.get());
                        }
                    } else if (category == ONE_WAY_PLATFORM) {
                        objects[row][col] = new OneWayPlatformLevelObject(gameEngine, of(col, row));
                    } else if (category == COLLIDING) {
                        final SolidLevelObject newSolidLevelObject = SolidLevelObject
                            .builder()
                            .build();
                        objects[row][col] = newSolidLevelObject;
                    }
                    // non-COLLIDING tiles without a single-tiled object stay as EMPTY_LEVEL_OBJECT
                    continue;
                }

                objects[row][col] = record.toLevelObject(
                    gameEngine,
                    of(col, row),
                    tile
                );
                objects[row][col].configure(new LevelObjectData(record.getData()));
            }
        }
        return objects;
    }
}
