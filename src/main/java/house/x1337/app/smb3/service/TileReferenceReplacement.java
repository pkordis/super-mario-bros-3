package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.ui.tile.Tile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.IntConsumer;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;

/**
 * Replaces one tile with another, or with the stamp made from it, in every stored level scene and world map, one at a
 * time.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class TileReferenceReplacement {
    private final LevelSceneService levelSceneService;
    private final WorldMapService worldMapService;

    /** @return how many stored level scenes and world maps there are */
    public int countAreas() {
        return levelSceneService.findTitlesById().size() + worldMapService.findTitlesById().size();
    }

    /**
     * @param progress told the number of level scenes and world maps done so far, after each one
     * @return the cells changed
     */
    public int replace(
        final int fromId,
        final int toId,
        final IntConsumer progress
    ) {
        final List<String> sceneIds = List.copyOf(levelSceneService.findTitlesById().keySet());
        final List<String> mapIds = List.copyOf(worldMapService.findTitlesById().keySet());
        int done = 0;
        int cells = 0;
        for (final String id : sceneIds) {
            cells += levelSceneService.replaceTile(id, fromId, toId);
            progress.accept(++done);
        }
        for (final String id : mapIds) {
            cells += worldMapService.replaceTile(id, fromId, toId);
            progress.accept(++done);
        }
        log.info("Replaced tile {} with {} in {} area(s): {} cell(s)", fromId, toId, done, cells);
        return cells;
    }

    /**
     * Puts the stamp made from {@code tile} in place of the tile in every stored level scene, or every stored world
     * map, whichever the tile's context is.
     *
     * @param progress told the number of level scenes or world maps done so far, after each one
     * @return the cells changed
     */
    public int replaceWithStamp(
        final Tile tile,
        final IntConsumer progress
    ) {
        int done = 0;
        int cells = 0;
        if (tile.getContext() == WORLD_MAP) {
            for (final String id : List.copyOf(worldMapService.findTitlesById().keySet())) {
                cells += worldMapService.replaceTileWithNpc(id, tile.getId(), tile.getReplacedByEnemyStampId());
                progress.accept(++done);
            }
        } else {
            for (final String id : List.copyOf(levelSceneService.findTitlesById().keySet())) {
                cells += levelSceneService.replaceTileWithStamp(
                    id, tile.getId(), tile.getReplacedByEnemyStampId(), tile.getReplacedByObjectStampId());
                progress.accept(++done);
            }
        }
        log.info("Replaced tile {} with its stamp in {} area(s): {} cell(s)", tile.getId(), done, cells);
        return cells;
    }
}
