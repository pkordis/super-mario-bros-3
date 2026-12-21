package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.repository.LevelRepository;
import house.x1337.app.smb3.util.converter.LevelConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

import static java.util.stream.Collectors.toCollection;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class LevelService implements LevelConverter {
    private final LevelRepository levelRepository;

    public List<Level> findByWorldMapId(final String worldMapId) {
        return levelRepository.findByWorldMapId(worldMapId)
            .stream()
            .map(this::toLevel)
            .collect(toCollection(ArrayList::new));
    }

    public List<Level> findByWorldMapIdAndType(
        final String worldMapId,
        final LevelType type
    ) {
        return levelRepository.findByWorldMapIdAndType(worldMapId, type).stream().map(this::toLevel).toList();
    }

    public void save(final Level level) {
        levelRepository.upsert(toLevelRecord(level));
        log.info("Saved level: id={}, map id={}, cell={}", level.getId(), level.getWorldMapId(), level.getCell());
    }

    public void delete(final Level level) {
        levelRepository.delete(level.getId());
        log.info("Deleted level: id={}, map id={}", level.getId(), level.getWorldMapId());
    }

    /** Stores {@code levels} as the map's whole set, so their cells match the map saved with them. */
    public void replaceAll(final String worldMapId, final List<Level> levels) {
        levelRepository.deleteByWorldMapId(worldMapId);
        for (final Level level : levels) {
            level.setWorldMapId(worldMapId);
            levelRepository.upsert(toLevelRecord(level));
        }
        log.info("Saved {} level(s) for map id={}", levels.size(), worldMapId);
    }

    public void deleteByWorldMapId(final String worldMapId) {
        levelRepository.deleteByWorldMapId(worldMapId);
        log.info("Deleted the levels of map id={}", worldMapId);
    }
}
