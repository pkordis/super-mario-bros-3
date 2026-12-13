<!-- Portals -->
## Editor: Pipe Portal Linkage (SMB3-38)

- **Level → Objects → Pipe Portal Linkage** (`PortalLinkageMenuItem`, last entry) opens
  `ui.editor.level.virtualobject.linkage.PortalLinkageWindow`. The window only renders
  `PortalLinkageModel`, which holds all the behaviour and is tested without Swing.
- **Two reads per open or refresh:** `reload()` calls `PortalService.findAll()` and
  `LevelSceneService.findTitlesById()` once each; partitioning, sorting, filtering and pair dedupe run in memory, so
  hundreds of portals are no concern. Only **saved** portals exist there: a scene must be saved before its new
  portals can be linked.
- **Lists:** one per type of free portals (by scene title, column, row), plus the linked pairs, each pair once with
  its way in first (`IN`, then `IN_AND_OUT`, then `OUT`; equal types by id). A portal whose partner is gone, or does
  not point back, is a pair with a missing exit, so it can still be unlinked. The filter matches a scene title or a
  description, ignoring case, across all four lists.
- **Slots:** a double-click puts `IN` in Entrance and `OUT` in Exit; `IN_AND_OUT` takes Entrance, then Exit, then
  replaces Exit. A portal already in a slot is ignored. A reload empties a slot whose portal is gone or was linked
  meanwhile. **Link** is enabled when both slots hold a pair `isLinkable` allows.
- **Open tabs follow:** after a link or unlink, every open editor tab's copy of the affected portals takes the stored
  `linksToId` (`LevelSceneTabs.getLevelSceneTabs()`, which walks the tab components, so imported and unsaved
  tabs are covered too). Saving would be safe anyway, because `replaceAll` keeps the stored links.
- **Refusals:** an `IllegalStateException` from the service (e.g. a portal linked meanwhile) is shown as a warning and
  the window re-reads everything.
