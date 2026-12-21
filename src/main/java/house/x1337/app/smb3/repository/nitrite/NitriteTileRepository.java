package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.repository.TileRepository;
import lombok.RequiredArgsConstructor;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.repository.ObjectRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static org.dizitart.no2.filters.FluentFilter.where;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteTileRepository implements TileRepository {

    private final ObjectRepository<TileRecord> tileObjectRepository;

    @Override
    public void insert(final TileRecord record) {
        tileObjectRepository.insert(record);
    }

    @Override
    public Iterable<TileRecord> findAll() {
        return tileObjectRepository.find();
    }

    @Override
    public Optional<TileRecord> findById(final int id) {
        for (final TileRecord record : tileObjectRepository.find(where("id").eq(id))) {
            return Optional.of(record);
        }
        return Optional.empty();
    }

    @Override
    public void updateMetadata(
        final int id,
        final TileType type,
        final String description,
        final int[] argbData,
        final Integer levelObjectId
    ) {
        final Document patch = Document.createDocument()
            .put("type", type != null ? type.name() : null)
            .put("description", description)
            .put("argbData", argbData)
            .put("levelObjectId", levelObjectId);
        tileObjectRepository.getDocumentCollection()
            .update(where("id").eq(id), patch);
    }

    @Override
    public void updatePixels(
        final int id,
        final String sha256,
        final int[] originalArgbData,
        final int[] argbData
    ) {
        final Document patch = Document.createDocument()
            .put("sha256", sha256)
            .put("originalArgbData", originalArgbData)
            .put("argbData", argbData);
        tileObjectRepository.getDocumentCollection()
            .update(where("id").eq(id), patch);
    }

    @Override
    public void updateReplacedBy(
        final int id,
        final Integer replacedByTileId
    ) {
        final Document patch = Document.createDocument().put("replacedByTileId", replacedByTileId);
        tileObjectRepository.getDocumentCollection()
            .update(where("id").eq(id), patch);
    }

    @Override
    public void updateReplacedByStamp(
        final int id,
        final String replacedByEnemyStampId,
        final String replacedByObjectStampId
    ) {
        final Document patch = Document.createDocument()
            .put("replacedByEnemyStampId", replacedByEnemyStampId)
            .put("replacedByObjectStampId", replacedByObjectStampId);
        tileObjectRepository.getDocumentCollection()
            .update(where("id").eq(id), patch);
    }

    @Override
    public void delete(final int id) {
        tileObjectRepository.remove(where("id").eq(id));
    }
}
