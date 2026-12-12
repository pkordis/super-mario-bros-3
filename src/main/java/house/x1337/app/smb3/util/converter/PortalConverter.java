package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.game.level.portal.PortalLinkRulesAware;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.repository.PortalRecord;

/**
 * Converts a portal between its domain shape ({@link Portal}) and the record it is stored as
 * ({@link PortalRecord}). The portal counterpart of {@link EnemyConverter}, implemented by
 * {@code PortalService}.
 */
public interface PortalConverter extends PortalLinkRulesAware {
    default Portal toPortal(final PortalRecord record) {
        return Portal.builder()
            .id(record.getId())
            .description(record.getDescription())
            .type(record.getType())
            .virtualObjectType(record.getVirtualObjectType())
            .levelSceneId(record.getLevelSceneId())
            .coordinates(record.getCoordinates())
            .linksToId(record.getLinksToId())
            .build();
    }

    /**
     * Flattens a portal into the record it is stored as.
     *
     * @param portal       the portal to store
     * @param levelSceneId the id of the scene being saved. It is written in place of the portal's own
     *                     {@code levelSceneId}, which is still {@code null} for a portal placed before the scene was
     *                     first saved.
     * @return the record
     */
    default PortalRecord toPortalRecord(final Portal portal, final String levelSceneId) {
        return PortalRecord.builder()
            .id(portal.getId())
            .description(portal.getDescription())
            .type(portal.getType())
            .virtualObjectType(portal.getVirtualObjectType())
            .levelSceneId(levelSceneId)
            .coordinates(portal.getCoordinates())
            .linksToId(portal.getLinksToId())
            .build();
    }
}
