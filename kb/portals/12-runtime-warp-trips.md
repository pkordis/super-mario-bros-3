<!-- Portals -->
## Runtime: warp trips (SMB3-116)

- **The portal of a warp note block** is the running scene's portal of virtual object type `PORTAL_WARP` (1 x 1,
  category `PORTAL`) whose `coordinates` are the block's cell (`LevelScenePlayerWarpCapabilities.beginWarpAscent`,
  looked up in `LevelScene.getPortals()`). It may be missing, when the scene was not saved or was authored without
  it.
- **Request:** a boosted launch off the block starts the warp ascent. Once the player's feet are above the top of the
  view, `tickWarpAscent` publishes `PortalTransitRequestedEvent(portalId, inputHandlerId)` once (`warpTransitPublished`,
  as `pipeTransitPublished` guards the pipe's). A missing portal sends a null id, and `PortalTransit` restarts the
  level with no fade, as for an unlinked pipe.
- **Trip:** the pipe trip's, unchanged: `PortalTransit` resolves the link (`destinationOf`), fades out, swaps the
  scene unless the link stays inside it (`LevelRunStart.carryOver`, so the timer, suit and P-meter carry over) and
  fades in.
- **Arrival by the destination's type** (`PortalTransit.arrive`, `arrivesThroughAPipe`): a pipe portal
  (`VirtualObjectType.isPipe()`, or no type at all, as portals saved before `PORTAL_WARP` have) keeps
  `beginPipeExit(portal)` + `centreVerticalScrollOn(portal)`; any other type (the `PORTAL_WARP` `OUT` / `IN_AND_OUT`
  arrival point) calls `beginWarpArrival(portal)`. A pipe `IN` may lead to a warp `OUT` and a warp block to a pipe
  `OUT`; each arrives the way its destination portal says. `beginPipeExit` drops any warp state, and
  `beginWarpArrival` drops any pipe state and both transit flags.
- **`beginWarpArrival(portal)`** (`LevelScenePlayerWarpCapabilities`): the box's left edge on the portal's left edge,
  Y = row × 16 + 48 with the portal's anchor row (the feet 4 cells below the portal's bottom edge), at rest,
  airborne, in front of the foreground layers, `CameraState.setTarget(node)`, and in a player-driven scene the
  vertical scroll snapped (`LevelSceneVerticalScroll.snapTo`) on the middle of the coming rise. Once the fade-in is
  over (`FadingEngine.isHaltingGameplay()` false; until then the player only snapshots), the soft rise: 47 ticks of
  DY -47/16 easing by a sixteenth to 0, 70.5 px in all, peaking with the feet 6.5 px above the portal's bottom edge.
  No input, collision or hurt during it, and gameplay is not halted. Then normal physics.
- **Tests:** `PortalTransitTest` (a pipe going to a warp portal, a warp block going to a pipe, a request with no
  portal), `PlayerWarpTripTest` (the request, the arrival and the rise).
