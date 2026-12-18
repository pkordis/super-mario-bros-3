# Screen Fades

The ROM has one palette fade engine (dasm prg026.asm:1997-2240) that every context reuses with different timing.
The port's counterpart is `game.engine.fade.FadingEngine` (SMB3-39).

## What the ROM does

- `Palette_PrepareFadeOut` / `Palette_PrepareFadeIn` load `Fade_Level = steps` and `Fade_Tick = framesPerStep`, over
  **all 32 palette entries**: the four background palettes (the status bar's included) and the four sprite palettes.
  The status bar fades with the level.
- `Palette_DoFadeOut` / `Palette_DoFadeIn` run once per frame and decrement `Fade_Tick` **before** testing it, so the
  steps land on frames `framesPerStep`, `2 × framesPerStep`, ...
- Out: each step subtracts `$10` from every entry, clamped to `$0F` black; four steps reach black from any colour.
- In: preparing writes `Pal_Data - $30` at once (three rows dark, black where that underflows); each step adds `$10`
  until the target, so the colours are back after three steps and the fourth changes nothing.
- `Palette_FadeIn` / `Palette_FadeOut` loop VSync + step until `Fade_Level == 0`, so **nothing else runs** during a
  fade. `HandleLevelJunction` waits one more VSync after a fade-out to commit the black palette, then turns the
  display off.

| Profile         | Steps × frames | Blocking | Source                                                     |
|-----------------|----------------|----------|------------------------------------------------------------|
| `STANDARD`      | 4 × 4          | yes      | prg026 `Palette_FadeIn` / `Palette_FadeOut`; junctions, level entry/exit, map, bonus, game over, 2P Vs |
| `TOAD_AND_KING` | 11 × 4         | no       | prg027 `Palette_*TK`; the King's room and letter (7 steps hold) |
| `TITLE`         | 4 × 5          | no       | prg024 `Title_PalFadeIn` (precomputed palettes)            |

Not ported yet: `FadeOut_Cancel` (the Spade game skips the next fade-out), mono flashes. The map's entry border wipe
is the closing border, below.

## The port

- `FadeProfile` is an enum of the profiles above (`getSteps()`, `getFramesPerStep()`, `isBlocking()`); a new context
  with its own timing is a new constant.
- `FadingEngine` (`@Singleton`): `fadeOut(profile, onComplete)`, `fadeIn(profile, onComplete)`,
  `tick()`, `getDarkness()`, `isFading()`, `isFadingIn()`, `isHaltingGameplay()`, `updateSprites(scene, levelScene)`,
  `reset()` (which also forgets the sprites it hid). Its only jME types are the scene's spatials, for the sprites.
  - Darkness is the share of the four brightness rows the colours are down: out `min(4, steps done) / 4`, in
    `max(0, 3 - steps done) / 4`. A standard fade-out reads 0, ¼, ½, ¾, 1 on ticks 1-3, 4-7, 8-11, 12-15, 16+; a
    fade-in reads ¾ from the moment it starts, then ½, ¼, 0 from tick 12.
  - A fade-out completes on tick `steps × framesPerStep + 1` (the committing VSync) and the screen is then **held
    black** until `fadeIn` or `reset`. A fade-in completes on its last step.
  - `onComplete` runs once, inside `tick()`, after the state is settled, so it may start the next fade. Work that
    swaps scenes must be `enqueue`d, not done inside the tick.
  - Starting a fade replaces the running one; the replaced one's callback never runs.
- `GameEngine` ticks it **first** in each 60 Hz tick, outside the halt branch, and `isGameplayHalted()` includes
  `isHaltingGameplay()`: a blocking fade (running or held black) freezes the timer, the active objects and
  non-halting players. Score captions still advance through `MotionManager::updateWhileHalted`, as in other halts;
  the ROM runs nothing at all. `simpleInitApp` resets it, since the singleton outlives every engine.
  `GameEngine.getFadingEngine()` is how gameplay code reaches it.
- `FadeOverlayState` draws the darkness as a black `Unshaded` quad at that alpha, in a post view with **its own
  camera over the whole window** (the game camera stops above the HUD). The camera sets its own view direction
  rather than trusting the clone's. The quad is culled at darkness 0, and the node is settled after every change,
  since it is outside `rootNode`.
- **Post-view order** is creation order: `ForemostSpriteOverlay.prepare` builds the foremost sprites' view in
  `simpleInitApp`, then `FadeOverlayState` and `FrameCaptureState` build theirs when they initialise, in attach order.
  So the fade darkens the tail-flash sprites, and frame captures (key 9) record the fade.
- The hues are not exact: the NES darkens each entry within its own colour, a black overlay dims everything evenly.
  Exact colour would need a palette shader.

## Sprites during a level's fade-in (SMB3-123)

### What the ROM does

- A level load clears every sprite (`Sprite_RAM_Clear`, prg030, after `LevelLoad_ByTileset` and after `PRG030_89AB`).
- `Palette_FadeIn` (prg026, called at `PRG030_8B9A` for a level and its areas) is a loop of its own: it brightens the
  palette and waits for each vblank, and runs no game frame. So nothing draws a sprite until it is over.
- The scene fades in as background only: tiles, blocks, pipes and coins (all background tiles). The player, enemies,
  platforms, Toad and every effect appear together on the level loop's first frame, already where and how that frame
  puts them.
- This holds for every level fade-in: entering a level from the map, a Toad House, and the far side of a pipe or a
  warp (the area reloads through `PRG030_897B` and fades in the same way).

### The port

- `GameEngine.isLevelSceneFadingIn()`: a level scene (`GameContext.LEVEL_SCENE`) under a blocking fade-in
  (`FadingEngine.isFadingIn()`: blocking, running, direction in). A fade-out never counts; the map neither.
- **Hidden:** `FadingEngine.updateSprites(rootNode, levelScene)` runs last in every rendered frame
  (`GameEngine.simpleUpdate`). While the scene fades in, it culls every child of the root node that is not marked as
  background, each frame, so a sprite spawned or re-shown meanwhile is hidden too. It keeps each one's own cull hint
  from before and gives it back once the fade is over, so a sprite that was hidden for its own reasons stays hidden.
- **Background** is a spatial carrying the user data `FadingEngine.BACKGROUND` = `true`: the baked tile
  layers (`GameEngineRenderer.renderLevelTiles`; the shimmer and the coin animations are drawn into them), the Toad
  House's message board and its open chest lid. Anything else attached to the root node is a sprite.
- **The player waits:** `LevelScenePlayer.updateFrame` returns at once while the scene fades in (after holding the
  scroll), whatever it was doing, so a pipe exit or a warp rise starts once the scene shows, as in the ROM.
- **The first frame:** the fade-in completes inside the tick's `FadingEngine.tick()`, before the players update, so
  that tick runs the player, and the render after it is the first to show the sprites.
- **Tests:** `FadingEngineSpritesTest`, `FadingEngineTest.onlyABlockingFadeInCountsAsFadingIn`,
  `PlayerFrozenTest.thePlayerWaitsForTheFadeIn`.

## The closing border (SMB3-110)

Entering a Level from the world map does not fade the palette: black closes in from the edges of the map screen.

- **What the ROM does.** prg030 sets `Map_EntTran_Cnt = $30`, plays `SND_MAPENTERLEVEL` and loops once per frame,
  decrementing the count until it goes below 0: 49 frames. Each frame the NMI calls `Map_EnterLevel_Effect` (prg026),
  which writes black tiles (`$FF`) along one edge of the nametable, the four in turn (`Map_EntTran_BorderLoop`: top,
  bottom, right, left), then moves that edge one 8 x 8 tile inward along a diagonal (`Border_Top` +33, `Border_Bottom`
  -31, `Border_Right` +31, `Border_Left` +33), the top and bottom runs getting 2 tiles shorter after each bottom pass
  (`Map_EntTran_TBCnt`), the sides after each left pass (`Map_EntTran_LRCnt`). The screen is 32 x 24 tiles above the
  status bar, so after 12 rounds it is black. Sprites are hidden as the edge reaches them. After the loop it waits one
  VSync and turns the display off.
- **The status bar's top** (SMB3-111). After painting its edge, `Map_EnterLevel_Effect` checks `Map_EntTran_Cnt`: below
  6, and on a frame that painted the top or the bottom (horizontal update mode, `PPU_CTL1` bit 2 clear), it writes 32
  black tiles at `$2B00 + PRG026_ACCB[count]`, `PRG026_ACCB` = `$40, $40, $20, $00, $00, $00`. `$2B00` is row 24 of
  the nametable, the status bar's top border (`StatusBar` macro, prg030: `+$00` top border, `+$20` the WORLD / P-meter
  row, `+$40` the lives / score row, `+$60` bottom border, `+$80` and `+$A0` black). The table means rows 0, 0, 0, 1,
  2, 2 for counts 5 down to 0, a top-to-bottom wipe of the bar's top three rows.
- **Which frames write.** The NMI only runs the effect once `Map_EnterLevelFX` is 1, and prg030 sets it *after* the
  loop's first `GraphicsBuf_Prep_And_WaitVSync`: the first effect frame sees count 47, not 48. Effect `k` (from 0)
  has count `47 - k` and side `k % 4`, for `k` 0 to 47; the 49th effect (`k` 48) runs in the VSync after the loop,
  with count `$FF`, which `CPY #$06` / `BGE` skips. Counts 5-0 fall on `k` 42-47, sides right, left, top, bottom,
  right, left: only count 3 (top, row `+$00`) and count 2 (bottom, row `+$20`) write. So the top border goes black
  on the 45th tick and the WORLD / P-meter row on the 46th; the lives row and the bottom border stay until the display
  goes off after tick 49, and the whole screen is black from tick 50. (An earlier version of this note took the first
  count as 48 and got rows `+$00` on ticks 45-46 and `+$40` on tick 49.)
- **The port.** `ClosingBorder` counts the bands painted, 49 at most; band `n` (from 0) goes to side `n % 4`, so after
  `n` bands a side has `(n - side + 3) / 4` bands of 8 pixels: 104 at the top, 96 on each other side at the end.
- `FadingEngine.closeTheBorder(onComplete)` runs it: blocking (`isHaltingGameplay`), `getDarkness()` 0 while it
  closes, `getClosingBorder()` present while it runs. Ticks 1 to 49 paint a band each; tick 50, the ROM's committing
  VSync, completes it: the callback runs and the whole screen is held black (darkness 1, status bar included, as with
  the display off) until the next `fadeIn`.
- `FadeOverlayState` draws the bands as four black quads over the game area only (from the HUD's top edge up), so the
  status bar shows while the border closes; then its full-window quad takes over.
- **The HUD rows.** The port departs from the original here on purpose: the original only blackens the status bar's
  top two rows before the display goes off, which looked like a stray bar over the HUD. `ClosingBorder` instead sweeps
  the whole HUD from the top: `isHudRowBlack(row)` (0 at the top) is true once more than `BANDS - HUD_ROWS + row`
  bands are painted, `HUD_ROWS` = 6 rows of 8 pixels (the HUD's 48). Row 0 goes black on tick 44 and row 5 on tick 49,
  the last band, one row a tick, so rows 1 and 2 (the top border and the WORLD / P-meter row of `hud_base.png`) go
  black on ticks 45 and 46, the original's timing for those rows. `FadeOverlayState` covers each black row with a
  full-width quad, row `r` from `8r` to `8(r + 1)` pixels under the HUD's top edge. Tick 50 then holds the whole
  window black.
- `WorldMapTesterSession.onLevelEntryRequested` uses it in place of the `STANDARD` fade-out; the level then fades in
  as before. 49 ticks against the fade-out's 17.
