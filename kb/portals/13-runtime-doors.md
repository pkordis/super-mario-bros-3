<!-- Portals -->
## Runtime: doors (SMB3-129)

**What the original does** [research] (dasm prg008.asm, `PRG008_A83F`, inside `Player_DetectSolids`' tile pass):

- The door tile is the head tile, `Level_Tile_Head`, probed at `X+8` and `Y+10` (large, standing) or `Y+20` (small or
  ducking), the same probe as the low-clearance check. `TILEA_DOOR2` works in every tileset, `TILEA_DOOR1` in the
  fortress tileset only. Doors are two tiles stacked (`LoadLevel_Door1/2`, prg014).
- It needs a fresh press of Up (`Pad_Input`, not `Pad_Holding`) and `Player_InAir = 0`.
- It sets `Level_JctCtl` (3, the general junction, or 1, back to the map, when `Level_PipeNotExit` is clear), zeroes
  `Player_XVel` and snaps `Player_X` to the door's column (`(X + (X & 8 ? 16 : 0)) & $F0`, which is always the column
  the head probe is in). The junction then fades out, reloads and fades in as for a pipe (`HandleLevelJunction`,
  prg026), with no walk-in animation.

**The port:**

- `VirtualObjectType.DOOR`: 2 x 1 (as `PORTAL_VERTICAL`), white, label "Door Portal", category `PORTAL`, not a pipe.
  Placed anywhere inside the scene that no other portal covers (`PortalPlacementRules`, `DOOR_OFF_GRID`,
  `DOOR_OVERLAPS_ANOTHER_PORTAL`), offered `IN`, `OUT` and `IN_AND_OUT`, linked in the Pipe Portal Linkage window like
  any portal. The editor's dialogs say "Door Portal" (`PortalPrompt.portalNoun`).
- `LevelScenePlayerDoorCapabilities.enterDoorIfPossible`, called right after `enterPipeIfPossible` in
  `LevelScenePlayer.updateFrame`. It reads `consumePress(HANDLER_UP)` on every tick it runs, so a press made away from
  a door is used up and holding Up while walking into one does nothing, as with `Pad_Input`. Grounded, not in a pipe,
  the head cell (`determineHeightOffset()`) inside an enterable `DOOR`.
- **The door must show in its frame** (`DoorFrameCoverage`). The door tiles are the drawn tiles in the portal's two
  cells on any layer but the air and the NPCs, whatever their type (doors painted on the air decorations, their layer
  before `DOOR` moved to the land decorations, still count, but do not move with a moving area). A door inside
  the moving area is drawn the area's offset lower while the portal stays where it was placed, so the door opens only
  while its tiles cover at least 27 of the frame's 32 pixel rows (about 85%, as in the original, where a door going up
  and down can be entered only while most of it is in place). A portal with no tiles in its cells never opens.
  Tests: `DoorFrameCoverageTest`, `PlayerDoorTripTest.aPortalWithoutItsDoorDoesNotOpen`.
- `beginDoorEntry`: `PlayerRuntimeState.enteredDoor` is set, X snaps to the door's column, the velocities are zeroed
  and `PortalTransitRequestedEvent` is published. While `isEnteringDoor()` the player only snapshots its position
  (`tickDoorEntering`) and cannot be hurt (`isHurtable`).
- `PortalTransit` runs the usual trip (fade out, swap scene unless it stays in the scene, fade in). A `DOOR`
  destination calls `beginDoorArrival` (stands the player in the door's bottom cell, X on its column, feet on its
  bottom edge, at rest, camera target set, every pipe, warp and door state cleared) and `centreVerticalScrollOn`.
- Not ported: the door tiles themselves (the author paints them as decoration and places the portal over them), the
  fortress-only `TILEA_DOOR1` rule and the door that goes back to the map.
- **Tests:** `PlayerDoorTripTest`, `PortalTransitTest.aTripToADoorStandsThePlayerInIt`,
  `PortalPlacementRulesTest.aDoorPortalNeedsNoPipeLip`.
