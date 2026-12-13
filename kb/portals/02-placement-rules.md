<!-- Portals -->
## Placement rules

`game.level.portal.PortalPlacementRules`: every cell inside the scene, and no overlap with another portal, for every
portal; a pipe portal (`isPipe()`) must also have every cell over a `PIPE_TERMINATION_PART` tile on the static
environment layer (`PIPE_BODY_PART` does not count). A `PORTAL_WARP` has no lip rule.
`validate(...)` (a default method since SMB3-116; the tab and `LevelSceneService` implement the interface) returns
the first broken rule as a sentence for the editor, worded "pipe portal" or "warp portal" (`WARP_OFF_GRID`,
`WARP_OVERLAPS_ANOTHER_PORTAL`). The runtime re-checks `isOverPipeTermination` because the pipe can be erased after
the portal was placed.

- `offeredTypes(type)`: a pipe portal may be `IN`, `OUT` or `IN_AND_OUT`; a warp portal from the palette `OUT` or
  `IN_AND_OUT` only, as its way in is the block's own portal.
- `isBlockBound(portal)`: a `PORTAL_WARP` of type `IN` is a warp note block's own portal. Nothing else marks it, so
  the rule needs no stored field and holds for saved scenes too.
