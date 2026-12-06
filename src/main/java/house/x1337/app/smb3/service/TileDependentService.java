package house.x1337.app.smb3.service;

import house.x1337.app.smb3.util.provider.TilesProvider;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;

public interface TileDependentService {
    TilesProvider getTilesProvider();

    default int tryMoveTile(final int tileId,
        final int[] targetIds,
        final int pastMoved,
        final boolean layerTypeMatches,
        final int[] tileIds
    ) {
        int moved = pastMoved;
        if (layerTypeMatches) {
            return moved;
        }
        for (int index = 0; index < tileIds.length; index++) {
            if (tileIds[index] == tileId) {
                tileIds[index] = NULL_TILE.getId();
                targetIds[index] = tileId;
                moved++;
            }
        }
        return moved;
    }

    /**
     * Puts {@code toId} in every cell of {@code tileIds} holding {@code fromId}.
     *
     * @return the cells changed
     */
    default int replaceTileIds(
        final int fromId,
        final int toId,
        final int[] tileIds
    ) {
        int replaced = 0;
        for (int index = 0; index < tileIds.length; index++) {
            if (tileIds[index] == fromId) {
                tileIds[index] = toId;
                replaced++;
            }
        }
        return replaced;
    }
}
