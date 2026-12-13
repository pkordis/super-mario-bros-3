<!-- Portals -->
## Storage

- One `PortalRecord` per portal in the `portals` collection (Mongo and Nitrite), keyed to its scene by
  `levelSceneId`. Portals are **not** embedded in the `levelScenes` document.
- `LevelSceneService` carries them with the scene:
  - `save` calls `PortalService.replaceAll(sceneId, portals)`: delete the scene's records, then insert the
    current list. Removing a portal in the editor therefore deletes its record on the next save.
  - `findLastEdited` and `findPage` attach each scene's portals. `findPage` must do this too, because the browse
    window's inline title/description edit saves the scene it holds, and an empty list would wipe its portals.
  - `delete` deletes the scene's portals.
- The converter writes the id of the scene being saved onto each record, not the portal's own `levelSceneId`, so a
  portal placed before the scene's first save still lands under the right scene.
- The user-visible texts still say "Pipe Portal" for pipe portals (SMB3-115 renamed the code, the collection and
  the stored `virtualObjectType` values only): the virtual object labels, the Place Pipe Portal window, the Pipe
  Portal Linkage menu item and window, and the placement and linking messages. Dialogs about a `PORTAL_WARP` say
  "Warp Portal" (SMB3-116).
