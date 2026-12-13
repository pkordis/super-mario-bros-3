<!-- P-Switch (switch block) — Knowledge Base -->
## 4. Invariants and traps

- **Every `BlockType` constant must have an identically named
  `LevelObjectTypeSingleTiled` constant** whose `instanceType` is `Block.class` —
  `Block.configure` resolves its type with
  `Enum.valueOf(LevelObjectTypeSingleTiled.class, blockType.name())`. A missing
  counterpart throws at configure time.
- **`Block.getAnimator()` duplicates the type→animator mapping.** It is a `switch` on
  `blockType` (the note block has its own, `NoteBlockAnimator`, see `kb/note-block.md`), while registration at level load goes through
  `Animator.Registry.findSuitableLevelSceneObjectAnimator(type)` driven by each animator's own
  `getSupportedTypes()`. If the two disagree, `hit()`'s `unregisterAt` reaches an
  animator that never held the block and the real one keeps repainting the tile forever
  — the tile appears to animate after being spent. Keep both sides in sync when adding a
  flavour.
- **Retiring a tile that animates**: always `unregisterAt(offset)` on the owning animator
  *before* baking replacement art, or the next frame flip paints over it.
- **Layer consolidation is lossy — never clear a cell to empty.** The collision grid is built from
  `getTilesOfConsolidatedLayers()`, where a higher layer *overwrites* the cell, so a walkable
  decoration sharing a cell with an interactive brick leaves no `LevelObject` behind it. Clearing the
  cell on removal therefore deleted the decoration from collision while the renderer kept drawing it
  (layers are separate geometries) and the player fell through visible ground. `removeLevelObjectAt`
  now restores the grid's `underlayObjects` view — the same level consolidated *without* its
  interactive-objects layer (`getTilesOfLayersBelow(INTERACTIVE_OBJECTS)`) — which fixes brick breaking
  and coin collection too, not just the P-Switch. The underlay is one level deep and its objects are
  deliberately **not** registered with any animator, since an exposed underlay tile is static art.
- **Z order**: the interactive-objects layer is order 4 ⇒ `Z = 0.04`; block bounce is
  `0.05`. `Z_DEPTH_POOF = 0.045f` sits between, so the poof covers the switch but passes
  behind the empty block bouncing out of the spawner.
- **The shake must be applied outside the camera's level-bounds clamp.** `CameraState.update`
  adds it after `clipping.clamp` and after the pixel snap, and deliberately not into the stored
  `position` field (which `getActiveObjectRegion` reads). Folding it into the vertical-scroll
  provider — the literal `Level_VertScroll += offset` port — looks right but gets swallowed by
  `Clipping.clamp` in a horizontal level, whose camera Y is pinned at `minCameraY`.
- **Never interpolate the shake.** Unlike `LevelSceneVerticalScroll.interpolate`, the offset is a
  step function held for a whole 60 Hz tick; easing it across render frames smears the jitter away.
  Same reason its countdown lives in the sim loop, not in the per-render-frame `CameraState.update`.
- **Texture row order**: `GameRenderer.loadTexture(rgbData, dimensions)` emits source rows in
  reverse, because jME3 reads the buffer bottom-up — so the 2-arg call yields the **upright** image
  and `loadTexture(..., true)` the vertical mirror. `PoofAnimation` had its own hand-rolled copy of
  that loop with the labels inverted (its `flipVertically = false` was the mirrored one); it now uses
  the shared helpers, so the mirror phase of the puff is the opposite of what shipped before. The two
  states are exact mirrors and the ROM's own phase comes from the global `Level_NoStopCnt`, so this is
  a phase difference, not a correctness one.

---
