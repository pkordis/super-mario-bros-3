package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.repository.PortalRecord;
import house.x1337.app.smb3.repository.PortalRepository;
import house.x1337.app.smb3.util.converter.PortalConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static java.util.stream.Collectors.toCollection;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class PortalService implements PortalConverter {
    private final PortalRepository portalRepository;

    public List<Portal> findByLevelSceneId(final String levelSceneId) {
        return portalRepository.findByLevelSceneId(levelSceneId)
            .stream()
            .map(this::toPortal)
            .collect(toCollection(ArrayList::new));
    }

    public Optional<Portal> findById(final String id) {
        return portalRepository.findById(id).map(this::toPortal);
    }

    public List<Portal> findAll() {
        return portalRepository.findAll()
            .stream()
            .map(this::toPortal)
            .collect(toCollection(ArrayList::new));
    }

    /**
     * Replaces a scene's stored portals with {@code portals}, keeping the links.
     *
     * <p>The database owns the links, not the editor: a tab loaded before a link was made still holds
     * {@code linksToId == null}, so every portal that is already stored keeps its stored {@code linksToId}, and a new
     * one starts free. A stored portal missing from {@code portals} was removed in the editor, so whichever portal
     * was linked to it is freed.
     *
     * @param levelSceneId the saved scene's id
     * @param portals      the scene's portals as the editor holds them, or {@code null} for none
     */
    public void replaceAll(
        final String levelSceneId,
        final List<Portal> portals
    ) {
        final Map<String, String> storedLinks = new HashMap<>();
        for (final PortalRecord stored : portalRepository.findByLevelSceneId(levelSceneId)) {
            storedLinks.put(stored.getId(), stored.getLinksToId());
        }
        final List<PortalRecord> records = portals == null
            ? List.of()
            : portals.stream().map(portal -> toStoredRecord(portal, levelSceneId, storedLinks)).toList();
        final Set<String> removedIds = new HashSet<>(storedLinks.keySet());
        records.forEach(record -> removedIds.remove(record.getId()));

        portalRepository.deleteByLevelSceneId(levelSceneId);
        portalRepository.insertAll(records);
        portalRepository.clearLinksTo(removedIds);
        log.info(
            "Saved {} portal(s) for scene id={}, freed the partners of {} removed one(s)",
            records.size(),
            levelSceneId,
            removedIds.size()
        );
    }

    /**
     * Deletes a scene's portals and frees every portal, in any scene, that was linked to one of them.
     *
     * @param levelSceneId the deleted scene's id
     */
    public void deleteByLevelSceneId(final String levelSceneId) {
        final List<String> ids = portalRepository.findByLevelSceneId(levelSceneId)
            .stream()
            .map(PortalRecord::getId)
            .toList();
        portalRepository.deleteByLevelSceneId(levelSceneId);
        portalRepository.clearLinksTo(ids);
        log.info("Deleted the {} portal(s) of scene id={}", ids.size(), levelSceneId);
    }

    /**
     * Links two free portals to each other, as stored in the database.
     *
     * @param firstId  one end
     * @param secondId the other end
     * @throws IllegalStateException when either portal is missing, both ids are the same, either portal is already
     *                               linked, or their types cannot form a pair
     */
    public void link(final String firstId, final String secondId) {
        if (Objects.equals(firstId, secondId)) {
            throw new IllegalStateException("A pipe portal cannot be linked to itself: " + firstId);
        }
        final PortalRecord first = stored(firstId);
        final PortalRecord second = stored(secondId);
        if (first.getLinksToId() != null || second.getLinksToId() != null) {
            throw new IllegalStateException(
                "Only free pipe portals can be linked: %s, %s".formatted(firstId, secondId)
            );
        }
        if (!isLinkable(first.getType(), second.getType())) {
            throw new IllegalStateException(
                "Pipe portals of types %s and %s cannot be linked".formatted(first.getType(), second.getType())
            );
        }
        portalRepository.updateLinksToId(firstId, secondId);
        portalRepository.updateLinksToId(secondId, firstId);
        log.info("Linked portals {} and {}", firstId, secondId);
    }

    /**
     * Frees a portal and, when its partner still exists and points back at it, the partner too. A portal whose
     * partner is gone is simply freed.
     *
     * @param id the portal to unlink
     */
    public void unlink(final String id) {
        final Optional<PortalRecord> portal = portalRepository.findById(id);
        if (portal.isEmpty() || portal.get().getLinksToId() == null) {
            return;
        }
        final String partnerId = portal.get().getLinksToId();
        portalRepository.updateLinksToId(id, null);
        portalRepository.findById(partnerId)
            .filter(partner -> Objects.equals(partner.getLinksToId(), id))
            .ifPresent(partner -> portalRepository.updateLinksToId(partnerId, null));
        log.info("Unlinked portal {} from {}", id, partnerId);
    }

    private PortalRecord toStoredRecord(
        final Portal portal,
        final String levelSceneId,
        final Map<String, String> storedLinks
    ) {
        final PortalRecord record = toPortalRecord(portal, levelSceneId);
        record.setLinksToId(storedLinks.get(portal.getId()));
        return record;
    }

    private PortalRecord stored(final String id) {
        return portalRepository.findById(id)
            .orElseThrow(() -> new IllegalStateException("No stored pipe portal with id " + id));
    }
}
