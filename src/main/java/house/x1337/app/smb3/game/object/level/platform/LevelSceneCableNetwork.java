package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.game.object.level.cable.CableCogLevelObject;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.CABLE;
import static house.x1337.app.smb3.model.game.Coordinates.of;

/**
 * The cables of a running level: the {@code CABLE} tiles of the land decorations layer, each drawing its cable with
 * the pixels that are not transparent. The cogs are the cable cog objects of the level's terrain.
 */
public record LevelSceneCableNetwork(
    LevelSceneLayer landDecorations,
    StaticEnvironmentCollisionGrid collisionGrid
) implements CableNetwork {
    @Override
    public List<Coordinates> cablePixelsIn(final Coordinates cell) {
        final Tile[][] tiles = landDecorations == null ? null : landDecorations.getTiles();
        if (tiles == null || cell.y() < 0 || cell.y() >= tiles.length || cell.x() < 0
            || cell.x() >= tiles[cell.y()].length) {
            return List.of();
        }
        final Tile tile = tiles[cell.y()][cell.x()];
        if (tile == null || tile.getType() != CABLE || tile.getArgbData() == null) {
            return List.of();
        }
        final List<Coordinates> pixels = new ArrayList<>();
        final int[] argb = tile.getArgbData();
        for (int index = 0; index < argb.length; index++) {
            if ((argb[index] >>> 24) != 0) {
                pixels.add(of(
                    cell.x() * TILE_SPRITE_SIZE + index % TILE_SPRITE_SIZE,
                    cell.y() * TILE_SPRITE_SIZE + index / TILE_SPRITE_SIZE
                ));
            }
        }
        return pixels;
    }

    @Override
    public boolean isCogAt(final Coordinates cell) {
        return collisionGrid != null && collisionGrid.getLevelObjectAt(cell) instanceof CableCogLevelObject;
    }

    @Override
    public boolean isAutoStartCogAt(final Coordinates cell) {
        return collisionGrid != null && collisionGrid.getLevelObjectAt(cell) instanceof final CableCogLevelObject cog
            && cog.isAutoStart();
    }
}
