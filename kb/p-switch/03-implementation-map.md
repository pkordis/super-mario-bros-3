<!-- P-Switch (switch block) — Knowledge Base -->
## 3. Implementation map

| Concern | Type |
|---|---|
| Spawner flavours | `BlockType.BRICK_SWITCH_BLOCK_SPAWNER` / `QUESTION_SWITCH_BLOCK_SPAWNER`, handled in `Block` |
| Switch tile | `game/object/level/block/SwitchBlock` + `animation/SwitchBlockAnimator` |
| Pressed tile | `game/object/level/block/PressedSwitchBlock` (non-collidable, static art) |
| Press dispatch | `LevelObject.onCollisionFromAbove`, fired by `StaticEnvironmentCollisionGrid` |
| Screen shake | `game/camera/LevelSceneVibration` (`@Singleton`) |
| Active window | `game/time/PowerSwitchTimeWindow` (singleton), ticked by `StaticEnvironmentCollisionGrid`; lives for the level run, see §2.4.1 |
| Brick→coin look | `BrickBlockAnimator.getFramePixels` override + `sprites/object/coin/flipping/frame_0.png` |
| Brick→coin collision | `Block.isCollidable()` / `Block.onTailAttack` guard |
| Brick→coin collection | `LevelObject.onPlayerOverlap` ← the grid's `tick()` → `resolvePlayerOverlaps()` |
| Poof | `game/object/level/effect/{PoofAnimation,PoofMotionManager}` + `model/game/effect/PoofSequence` |
| Assets | `sprites/object/block/switch/frame_{0,3}.png`, `pressed.png`, `sprites/effect/poof/frame_{0,3}.png` |

### Press flow
`onCollisionFromAbove` → guard on `pressed` → `switchBlockAnimator.unregisterAt(offset)`
→ place `PressedSwitchBlock` in the grid → `paintToBakedTexture(pressed art)` →
`gameEngine.getLevelSceneVibration().powerShake()`.

### Shake flow
`LevelSceneVibration` is a singleton owned by `GameEngine`: reset in `setupLevel`, ticked last in
each 60 Hz step of `simpleUpdate` (matching `Player_DoSpecialTiles` → `Player_DoVibration`), and
read by `CameraState` through `setVibrationProvider`, installed next to `setVerticalScrollProvider`
in `LevelScenePlayer.updateInCameraState` (so the world map never shakes). Any future caller —
Koopaling slam, etc. — just needs its own named preset beside `powerShake()`.

### Brick↔coin flow (feature 5)
`PowerSwitchTimeWindow` (`game/time/`) belongs to **`StaticEnvironmentCollisionGrid`**, not the engine:
the press is a tile event the grid dispatches, and everything the window changes is a tile lookup the
grid answers. The grid takes it as a constructor argument from `toCollisionGrid`, but the window outlives the grid:
since SMB3-69 only a fresh `buildLevel` resets it, so a pipe into another scene carries it over (§2.4.1). `SwitchBlock`
opens it with `collisionGrid.pressPowerSwitch()`, and `GameEngine` only drives the clock: one `collisionGrid.tick()`
per sim step (once per step, *not* per player, or a 2P scene would count down twice as fast), or
`countDownPowerSwitchTimeWindow()` on a step a player halts. Nothing is
written to the level grid — both halves are read-time, exactly as `PSwitch_SubstTileAndAttr` is:

- **Look**: `BrickBlockAnimator.getFramePixels(frame)` returns the coin sprite instead of the brick
  frame while the window is open, so *all three* brick flavours it owns (no-reward, with-reward,
  brick spawner) wear a coin — which is what the ROM's CHR bank override does too (§2.5). `update()`
  also fires `repaintCurrentFrame()` on the open/close edge, so the swap lands on the same tick rather
  than up to 8 ticks later. The frame counter keeps advancing (every frame resolves to the same coin),
  which self-heals a tile another effect repainted mid-window — the ROM instead pins the animated bank,
  same visible result. This animator reads the window singleton via `getBean` rather than through the
  grid, because animators are singletons handed only a geometry and dimensions — they have no level
  context.
- **Collision**: `Block.isCollidable()` returns `false` while
  `!hasReward() && gameEngine.getCollisionGrid().isPowerSwitchActive()`, and `onTailAttack`
  early-returns in the same condition. The grid consults `isCollidable()` live on every probe
  (`StaticEnvironmentCollisionGrid:327`, `:376`), so nothing needs restoring on expiry.
- **Collection**: the grid's own `tick()` runs `resolvePlayerOverlaps()` — a sweep over every level
  player, dispatching `LevelObject.onPlayerOverlap` to each cell that player's hitbox covers, the port of
  the ROM's `Level_Tile_Gnd*` detects — and then counts the window down, in that order so the final frame
  of the window can still be collected. `Block.onPlayerOverlap` collects when coin-substituted: unregister
  from the animator → erase the tile → `removeLevelObjectAt` → `playerData.addCoin()`. Permanent and
  score-free, per §2.6.
  <br>**Trap**: the sweep is gated on `hasOverlapSensitiveTiles()`, which today is just
  "P-Switch window open". Any new pass-through tile (a placed coin, a muncher, `TILEA_PSWITCHCOIN`) must
  add its own term there or its `onPlayerOverlap` will silently never fire. The ROM has no such gate —
  `Player_DoSpecialTiles` runs every frame — and the sweep is only a handful of cell lookups, so the gate
  states intent rather than saving work.

Scoped-out for now: real `Coin` objects do **not** turn into bricks (the ROM's substitution is
bidirectional), and munchers / `TILEA_PSWITCHCOIN` have no port yet. Note `Coin.onCollisionWith` is
still dormant — nothing inserts level coins into the active-object broadphase — so `onPlayerOverlap` is
the obvious way to make placed coins collectable when that is picked up.

### Spawn flow
`Block.hit` → `dispenseReward` → `onSwitchBlockDispensed` → place `SwitchBlock` above,
register with its animator, bake frame 0, then `PoofMotionManager.spawn` at the same cell.
A spawner's contents are ordinary tile-record data (`reward: SWITCH_BLOCK`), set in the DB like any
other block's reward — `Block.configure` reads it, nothing is hardcoded per flavour.

---
