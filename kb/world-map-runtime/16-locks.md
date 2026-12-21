<!-- World map runtime -->
## 16. Locks (SMB3-131)

A lock (gate) is a world map NPC of type `LOCK` ("Lock / Gate") on Active Map Objects. It does nothing and blocks its
cell from every direction until the fortress that opens it is cleared. Which fortress that is, is set in the editor
(`kb/world-map-editor.md`, section 18). Removing the lock shows what is under it, so the designer paints a path
under each lock.

### The original

`MO_DoFortressFX` (prg010, operation 8 of section 14, after the rubble and before the march). Boom Boom's spawn
parameter is copied by the ? ball into `Map_DoFortressFX` when the level ends; 0 means no effect.

- **The flash.** `Map_Intro_Tick = $20`, decremented every tick; `FX_MonoFlash_By_MapTick` sets the PPU's greyscale bit
  to `Map_Intro_Tick & 4`. So the screen, status bar included, is in colour for 1 tick, then grey and colour by turns
  every 4 ticks: grey on ticks 2-5, 10-13, 18-21 and 26-29 of the 32.
- **The poof.** When the count reaches 0: `SND_LEVELPOOF`, the lock's tile is replaced in memory and on screen
  (`FortressFX_MapTileReplace`, a horizontal or vertical path, a bridge in some worlds) and marked in
  `Map_Completions`, and the poof is drawn over the cell, `Map_ClearLevelFXCnt` 1 to 6 on `Counter_1 & 3` (section 15),
  about 28 ticks.
- The slots are per world (`FortressFX_W1` .. `_W8`, `FortressFX_VAddrH/L`, `FortressFX_MapLocation`), so one fortress
  opens at most one lock.

### This project

- **The association.** The fortress `Level` holds the lock's cell (`Level.lockCell`, `LevelRecord.lockCell`), so one
  fortress opens at most one lock, as in the original. Only a Level of type `FORTRESS` opens anything.
- **Walking.** `WorldMapRun.isWalkable` refuses a cell with a closed lock (`findClosedLockAt`). The patrol already
  keeps the brothers off every still NPC's cell.
- **Opening.** `returnFromLevel` after a clear: if the Level is a fortress whose `lockCell` holds a lock NPC not yet
  opened, the cell joins `openedLocks` at once and a `WorldMapLockBust` is made. `WorldMapReturn` plays it in the
  `LOCKS` stage (1 tick when there is none): ticks 1-32 the flash (`isGrey`, as above), on tick 33 `TANOOKI` (the
  project's poof sound) and the lock is gone, then the puff's frames as `WorldMapPoof`'s (0 for 8 ticks, 1-4 for 4
  each), over on tick 57. After a cleared fortress with a lock that is ticks 40-96 of the sequence, then the bonuses,
  the wait and the march.
- **Drawing.** `WorldMapPicture.drawNonPlayableCharacters(run)` leaves opened locks out (`WorldMapRun.showsStill`).
  While a bust runs, `WorldMapScene` draws its lock on its own map-sized quad and `WorldMapLockBustSprite` hides it at
  tick 33 and shows the puff (`sprites/map/level/poof`) centred on the cell at `PUFF_Z`.
- **The grey.** `WorldMapMonochrome` (`WorldMapContext`) swaps every textured quad under the map node for a grey copy
  of its texture (luminance 0.299 R + 0.587 G + 0.114 B, alpha kept; RGBA8 and ABGR8 images) and puts the colour ones
  back. A quad whose texture changes meanwhile (the brothers' frames, the badge) shows the new texture in colour. The
  status bar is not greyed. A post-processing filter was not used: the tester's AWT panel reads the frame buffer as a
  scene processor of the same view port, before a filter added later would draw.
- Tests: `WorldMapLockBustTest`, `WorldMapRunTest` (blocking, opening, the stage's ticks, no lock to open),
  `WorldMapMonochromeTest`.
