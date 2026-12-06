package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.IntConsumer;

/** Replaces one tile with another in every stored level scene and world map, one at a time. */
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
}
