<!-- Portals -->
## Model

- `VirtualObjectType` gives the `kind`, the footprint (`rows` × `columns`), the editor border `colour` and a `label`:
  - `PORTAL_HORIZONTAL`: 1 × 2, the lip of an upright or upside-down pipe.
  - `PORTAL_VERTICAL`: 2 × 1, the lip of a side pipe.
  - `PORTAL_WARP` (SMB3-116): 1 × 1, magenta, label "Warp Portal". Either a warp note block's own way in (see
    "Editor: the warp note block's portal") or a free `OUT` / `IN_AND_OUT` portal placed anywhere from the palette.
  - The boolean `pipe` property (`isPipe()`) is `true` for `PORTAL_HORIZONTAL` and `PORTAL_VERTICAL` only. It decides
    whether the pipe lip rule applies, and the "Pipe Portal" or "Warp Portal" wording of the placement dialogs.
  - All three are of kind `VirtualObjectKind.PORTAL`. The other types, the card (`kb/level-completion.md`) and
    the spawn point and the rendering starter (`kb/editor.md`, section 6), are not portals and never become a
    `Portal`.
- `Portal` (`model.game.portal`) holds `id`, `description`, `type` (`PortalType`), `virtualObjectType`,
  `levelSceneId`, `row` and `column`.
- **Anchor:** `row` / `column` is always the portal's **lowest leftmost** cell. Row 0 is the top of the scene, so the
  footprint covers rows `row - rows + 1` to `row` and columns `column` to `column + columns - 1`.
  `PortalCapabilities.cells()` / `occupies()` / `overlaps()` work this out; nothing else should.
- A portal is never written into a layer's `Tile[][]`. It belongs to the NPC layer only in the editor's sense: that
  is the layer it is placed and drawn on.
