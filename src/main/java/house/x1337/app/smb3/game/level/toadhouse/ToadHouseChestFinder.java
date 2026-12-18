package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.ui.tile.Tile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import static house.x1337.app.smb3.enumeration.TileType.TOAD_HOUSE_CHEST;

/**
 * Finds a scene's chests: each is two by two chest tiles, so a chest tile with an even run of chest tiles to its left
 * and above starts one, and chests may stand side by side. The chests are numbered from the left, then from the top.
 */
public final class ToadHouseChestFinder {
    public List<ToadHouseChest> find(final LevelScene levelScene) {
        final List<int[]> corners = new ArrayList<>();
        for (final LevelSceneLayer layer : levelScene.getLayersBottomToTop()) {
            final Tile[][] tiles = layer.getTiles();
            if (tiles == null) {
                continue;
            }
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    if (isChest(tiles, row, column)
                        && chestsBefore(tiles, row, column, 0, -1) % 2 == 0
                        && chestsBefore(tiles, row, column, -1, 0) % 2 == 0) {
                        corners.add(new int[] {column, row});
                    }
                }
            }
        }
        corners.sort(Comparator.<int[]>comparingInt(corner -> corner[0]).thenComparingInt(corner -> corner[1]));
        return IntStream.range(0, corners.size())
            .mapToObj(number -> new ToadHouseChest(number, corners.get(number)[0], corners.get(number)[1]))
            .toList();
    }

    /** @return how many chest tiles run from the cell next to this one, stepping by the row and column steps */
    private int chestsBefore(
        final Tile[][] tiles,
        final int row,
        final int column,
        final int rowStep,
        final int columnStep
    ) {
        int count = 0;
        while (isChest(tiles, row + rowStep * (count + 1), column + columnStep * (count + 1))) {
            count++;
        }
        return count;
    }

    private boolean isChest(
        final Tile[][] tiles,
        final int row,
        final int column
    ) {
        if (row < 0 || row >= tiles.length || column < 0 || column >= tiles[row].length) {
            return false;
        }
        final Tile tile = tiles[row][column];
        return tile != null && tile.getType() == TOAD_HOUSE_CHEST;
    }
}
