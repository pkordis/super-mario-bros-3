# Fortress - Knowledge Base

Everything fortress, phase 1 (SMB3-127): the FORTRESS scene type and its sprites, deadly lava, the Podoboo, the
Roto-Disc and Dry Bones. The boss, Boom Boom, came with SMB3-131 (`kb/boom-boom.md`). Not yet built: the Tanooki statue
(so the kills it deals are not wired), the two-disc Roto-Discs, Thwomps and Boos.

---

## The scene type

- `LevelType` has `DEFAULT`, `FORTRESS` and `TOAD_HOUSE`. The Save Scene window has a "Scene type" drop-down
  with every type but `TOAD_HOUSE`, `DEFAULT` selected unless the tab is a fortress (a Toad House tab shows `DEFAULT`;
  the save keeps it the Toad House anyway). `LevelSceneEditorTab.sceneType` carries it, `LevelSceneEditorTabFactory`
  reads and writes it.
- `LevelSceneService.save` stores the tab's choice (fortress or plain), except that the Toad House stays the Toad
  House: only `setToadHouse` sets or clears that type. `findTypeOf(id)` reads the stored type.
- Test Level Scene runs the scene with the tab's type; a stored Toad House runs as the Toad House.

## The fortress sprites

### What the original does [research]

- Fortress levels use tileset 2 and the `PalSet_Fort` palettes (prg027.asm:1489), selected by header byte 5 (e.g.
  `levels/Fortress/1-F.asm:6`: BG palette 4, object palette 8). Plains use `PalSet_Plains` (prg027.asm:1474).
- In every fortress BG palette the ? block, brick, coin, wood block and note block have their black turned to `$07`
  (dark crimson). Sprite palette 1 turns black into `$06` (dark red), palette 2 green `$2A` into cyan `$2C`, palette 3
  black into `$07`. So the Super Leaf, the mushrooms, the flower, the star, the scores, TIME-UP, the boomerang and
  most enemies change colour.
- Unchanged: the white note block, 1-UP, fireballs, poofs, the tail-hit flash, the Para-Goomba wings, `star_red`.
- The player's sprites do not change: the suit palette is written over the fortress player palette when the level
  starts (`Level_SetPlayerPUpPal`, prg008.asm:1081, called at :489). The star flash cycles through all four sprite
  palettes, so in a fortress it flashes in fortress colours (not reproduced).

### The port

- A sprite's fortress version is the PNG with the same path below `sprites/fortress/` as the default one has below
  `sprites/` (`FortressSpritePath`). 106 PNGs are there, rendered from the game's data (tiles) or recoloured with the
  fortress palettes (sprites); the export scripts were scratch work outside the repository.
- `SpriteSet` (a singleton) says whether the run uses the fortress sprites. `GameEngine.buildLevel` selects it when a
  run starts (not when it is carried through a pipe): fortress when the scene is `FORTRESS` or the World Map Level's
  type is `FORTRESS` (`WorldMapRun.isFortress`, passed by `WorldMapTesterSession` as
  `GameEngine.fortressLevel`). The selection holds through every scene the run goes on to.
- Pictures injected as `ImageResource`s (blocks, coins, rewards, scores): `ImageResourceConverter` attaches the
  fortress version as `ImageResource.fortressVersion`, and `getRgbData()` / `asTexture()` hand it out while the
  fortress set is selected.
- Textures loaded through jME (enemies, the boomerang, the Mini-Goomba): the animator resolves the path through
  `SpriteSetAware.resolveSpritePath`. Those animators drop their loaded sprites when the set changes.
- The block bounces and the brick break load their picture by path too, so `BlockBounceAnimation` (the brick, wood
  block and note block bounces) and `BrickBlockBreakAnimation` (the fragments) are `SpriteSetAware` and resolve it
  the same way. Before, a fortress run showed the plains brick, wood block and warp note block while they bounced,
  and plains fragments.
- The TIME-UP picture (`TimeUpOverlayState`) reloads its texture whenever the sprite set's path for it changes.
- **Level object tiles are drawn from the extracted sprites, never from the author's pixels.** Each
  `LevelObjectTypeSingleTiled` with a sprite names it in `picture` (game-enum JSON): the blocks (brick, ?, note, warp
  note, wood, P-Switch, pressed P-Switch, empty), the coin and the rewards. `LevelObjectPictures` resolves a tile of
  type `OBJECT_INTERACTIVE_SINGLE` through its level object record to that picture, in the default or fortress
  colours, and is used:
  - by the game's layer bake (`GameEngineRenderer.bakeLayerGeometry`), in the run's `SpriteSet`. `GameEngine.buildLevel`
    selects the set before it bakes the layers;
  - by `LevelObjectRecordCapabilities.toLevelObject` and `ImageResourceLoader.loadForLevelObjectType`, so a block's own
    picture (the empty block baked after a ? block is hit, its bounce) is the sprite and follows the set;
  - by the editor grid (`LevelSceneEditorGrid.imageOf`) only for its colours: the grid shows each tile's own stamp,
    marks and all. In a `FORTRESS` scene a level object's stamp is recoloured with its picture's fortress change
    (`LevelObjectPictures.inFortressColours`: every colour the default picture has where the fortress one differs is
    swapped the same way; other colours, such as a coin-count mark's white, stay). The Save Scene window repaints the
    grid after a change of type. The palette buttons keep the tiles' own pictures.
  A picture smaller than a tile (the Super Leaf, 16 x 14) stands on the tile's bottom edge, centred. The stored
  tiles stay in the database, classified as before; in the game only their pixels go unused for these types.
- Every other tile (terrain, pipes, decorations, the lava) is the author's: a fortress scene is built from fortress
  tiles there.
- The empty block, `sprites/object/block/empty/frame_0.png` and its fortress version, is `TILEA_BLOCKEMPTY` `$5F`
  rendered by `dev-toolbox/level/export_block_tile.py` with the BG pages and palettes of 1-1 and 1-F (the same
  renderer reproduces the ? block and wood block PNGs exactly, `--check`). In the fortress its black turns `$07`, as
  the ? block's, since both sit in BG palette group 1 (`$40-$7F`).

## Lava

### What the original does [research]

- `TILE2_LAVATOP` `$94` (surface) and `TILE2_LAVABOTTOM` `$95` (body), BG palette group 2 (`0F 06 27 16` in BG
  palette 4). Not solid (`Tile_Attributes_TS2`, prg021.asm:94): the player sinks in.
- `Player_DoLavaDonutArrowBounce` (prg007.asm:38-118) tests the tile under the player's feet (Y + 32, X + 8) each
  frame; `$94` calls `Player_Die` (prg007.asm:325-333, prg000.asm:5766) whatever the suit, star or shoe: the normal
  hop death.
- The surface animates with the level's CHR bank cycle `$60, $62, $64, $66`, one every 8 frames, in step with the
  ? blocks (prg030.asm:2294-2305). The body is the same in all four banks. While a P-Switch runs the bank is held at
  `$3E`, which gives the surface a fifth, still picture.

### The port

- `TileType.LAVA` is `NON_COLLIDING`, on the static environment layer, so the player and everything else sink into
  it, as in the original. The collision grid builds a `LavaLevelObject` for it; the surface is a lava tile with no
  lava above it.
- Each gameplay tick `StaticEnvironmentCollisionGrid.tick` lets every lava tile the player's box overlaps, surface or
  below, call `LevelScenePlayer.dieInLava()` (`resolveLavaContact`). That is wider than the original's single probe
  under the feet: any touch kills. The death is the time-up one (small at once, the 80-tick pause, the rise and fall)
  with `PlayerDeathKind.LAVA`, whatever the suit, flashing or star. The clock keeps its time, and there is no TIME-UP
  message: the death ends as a throe does (`PlayerDeathSequence`).
- `LavaAnimator` bubbles the surface in the static environment layer: `sprites/object/lava/lava_surface_1..4.png`,
  8 ticks each. While a P-Switch is active it shows `lava_surface_pswitch.png` instead, and repaints when the window
  opens or closes. It keeps bubbling while gameplay is halted (a death, the time-up, a fade): `updateWhileHalted`
  runs the same update. The original drives the surface from the frame counter, which runs through those halts. The
  ? blocks, bricks and coins follow the same counter there, but in the project they still stand still while halted.

## The Podoboo

### What the original does [research]

- **Variants:** `OBJ_PODOBOO` `$9E` jumps out of lava (prg005.asm:442-593); `OBJ_PODOBOOCEILING` `$53` drops from the
  ceiling (prg003.asm:634-718, only in 5-F2A). There are no others; the hand trap places ordinary `$9E`.
- **From the lava:** the placement is the top of the jump. It falls from there (visible), and when the tile under it
  (Y + 16, X + 3) is the lava surface it lands: the jump speed comes from `Podoboo_YVelByHeight`
  (prg005.asm:463-464), indexed by the whole tiles it fell, and it hides for 64-127 frames (`RandomN & $3F | $40`).
  Gravity 2/16 px a frame both ways, falling capped at 7 px a frame. So one movement routine, with a jump speed per
  placement height:

  | tiles fallen | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 | 15 | 16+ |
  |---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
  | Y speed (1/16 px) | -16 | -36 | -48 | -56 | -64 | -72 | -78 | -84 | -90 | -96 | -102 | -106 | -110 | -116 | -120 | -124 | -128 |

  Each brings it back to about the placement row. Rows 17-21 set an extra timer that has run out by the launch, so
  they behave like 16.
- **From the ceiling:** hidden for 64-127 frames, then it drops at +88 (5.5 px a frame), slowing by 2 every frame, to
  about 123 px below the start, climbs back up (capped at -112) and hides once above the start.
- **Look:** three 16 x 16 frames, 4 frames each; the art is the rising picture and it is flipped vertically while
  moving down. No palette cycling: the flicker is the frames. Palettes: fortress `$06 $30 $16`, Bowser's castle
  `$07 $30 $16`, hand trap `$0C $30 $16`. Box: `OAT_BOUNDBOX01`, 13 x 8 at (1, 2).
- **Kills:** touching or stomping it hurts (`OA3_NOTSTOMPABLE`). Immune to fireballs (they poof) and the tail. Killed
  by the star, a hammer, a kicked or carried shell, and a Tanooki statue or Kuribo's shoe landing on it
  (prg000.asm:3866-3868). While hidden nothing touches it. No sound of its own; the lava variant makes a splash on
  landing and before the leap.

### The port

- `Podoboo`, `EnemyType.PODOBOO` (fortress colours), `PODOBOO_CASTLE`, `PODOBOO_HAND_TRAP`. `data.direction`:
  `LOW_TO_HIGH` (default) or `HIGH_TO_LOW` (`PodobooDirection`).
- A Podoboo placed on a cell starts 8 px right of it when it leaps from the lava, as in the original, and on the cell
  when it drops from the ceiling (`PodobooDirection.shiftX`). The editor draws both on the cell.
- The star and a shell knock it out (the shell kill's motion); statue kills wait for the statue.
- **The splash** (`LavaSplashMotionManager`, `LavaSplashAnimation`, `LavaSplashTimeline`), as the original's
  `Podoboo_Splash` (prg000.asm:1672-1745) and `Splash_UpdateAndDraw` (prg007.asm:1947-2048): the lava kind splashes
  as it lands (from its Y - 4) and on its last tick in the lava. The splash's top is 19 px into the 16 px band of the
  point 4 px above that Y, at the Podoboo's X. Its count starts at 1 and goes up by 1 a tick and 1 more every other
  tick; it ends at 48 (31 ticks). The picture is count / 8: patterns `$11`, `$13`, `$15` (each with its mirror), then
  `$47` droplets as two 8 px halves that drift apart by ((count - 24) / 8) & 3 px and sink a pixel every other tick.
  On 2 ticks in 4 the droplets sparkle: upside down, in sprite palette 0, 1 or 2 (the drift). The original skips the
  splash when the object is partly off screen, and has two splash slots; neither is reproduced. Pictures:
  `sprites/effect/splash/` and its fortress version (CHR bank 0 for `$11`-`$15`, bank 4 for `$47`).

## The Roto-Disc

### What the original does [research]

- **Variants:** `$5A` clockwise and `$5B` counter-clockwise, one disc each; `$51`/`$60` two discs 180 degrees apart;
  `$5E`/`$5F` two discs turning opposite ways, meeting left and right, or above and below (prg003.asm:36-93). The
  second disc is not an object: the primary's coordinates mirrored about the placement (prg003.asm:6039-6191). By the
  code `$51` turns counter-clockwise and `$60` clockwise, the reverse of their names.
- **Pivot:** the object starts at its placement tile; the hub is a separate solid level tile (`TILE2_ROTODISCBLOCK`
  `$9E`, prg021.asm:881-885) the designer places under it. The radius is not a setting: always 50 px, centred 2 px
  right of the hub's top-left.
- **Motion:** no angle and no sine table. `RotoDiscSpin` (prg003.asm:5478-5567) moves by the velocities, then every
  second frame steps each velocity by 2/16 towards +40 or -40 and turns back at the limit. A turn takes 160 frames
  (2.25 degrees a frame). Clockwise starts at (-48, +3) with Y speed -40; counter-clockwise at (-48, -2) with +40.
- **Starting angle:** always due west when it spawns (prg003.asm:6011-6014). What the player sees depends only on when
  its column came into view. So the editor offers no start angle; if one is ever wanted, only the quarter points of
  the turn (0, 40, 80, 120 frames in) keep the original's path.
- **Collision:** hurts on any touch, a stomp included. Immune to the star (`OAT_HITNOTKILL`), fireballs and hammers
  (`OAT_WEAPONIMMUNITY`), the tail and shells. Only a Tanooki statue or Kuribo's shoe landing on it kills it. Box
  13 x 8 at (1, 2). It ignores the terrain.
- **Look:** two frames alternating every frame; the palette steps every 4 frames through 0 (the player's suit's), 1,
  2, 3, except on the first 4 frames of each 256, which show 1. No sound.
- **Deletion off-screen:** `ObjNorm_RotoDisc` calls `Object_DeleteOffScreen_N2` (prg003.asm:6193-6202), the wide
  variant (prg000.asm:4166-4190): deleted once 128 px past either edge, instead of the usual 48 px left / 32 px
  right. It spawns like any object, when the look-ahead reaches the pivot's column, but the disc starts 48 px west of
  the pivot and swings 50 px around it, so the usual margins would delete it at once.

### The port

- `RotoDisc` with `RotoDiscOrbit`, the velocity swing ported as it is (positions in sixteenths of a pixel), and
  `EnemyType.ROTO_DISC`. `data.direction`: `CLOCK_WISE` (default) or `COUNTER_CLOCK_WISE` (`RotoDiscDirection`). The
  disc starts in the west when it is spawned into the scene.
- `RotoDiscMotionManager` overrides `isPastTheDeletionEdge`: a disc is deleted only 128 px past either screen edge.
  With the default margins, a disc spawned by the left look-ahead (scrolling left) was deleted on its first tick and
  its placement released, so it only came back once the pivot's column reached a look-ahead again.
- The colour 0 picture is the default suit's, or the fire suit's when the closest player is Fire Mario.
- **Editor:** the author places the stamp on the pivot tile, and it is drawn there. The grid
  (`RotoDiscPlacementDrawing`) borders the pivot tile, draws a curved arrow inside it the way the disc goes round, and
  marks where the disc starts with `rotodisc_frame_1_palette_2.png` (`RotoDiscStartPicture`), joined to the pivot by its
  radius.
- **The hub:** with `data.hasHub` = `true` (`RotoDiscHub`), the pivot tile is an `EmptyBlock` in the collision grid,
  16 x 16 and solid whatever its picture, behaving as any empty block. It shows the stamp's rendering starter tile,
  painted into the interactive objects layer. `EnemySpawner` builds it when it reads the placements, so it is there
  from the level's start, before the disc comes into view; a rebuilt level builds it again. It sits on the
  placement's cell, so a stamp placed off the tile grid still gets its hub on the cell it starts in. Without it, the
  author can paint an ordinary solid tile: `sprites/enemy/rotodisc/hub/` holds the original's in the grey and red
  fortress palettes.
- Dual discs are not built.

## Dry Bones

### What the original does [research]

- `OBJ_DRYBONES` `$3F`, `ObjNorm_DryBones` (prg002.asm:4386-4459), its own collide routine `ObjHit_DryBones`
  (prg002.asm:4565-4601).
- **Walking:** the green Koopa Troopa's: 8/16 px a frame, the same mover and gravity, turns at walls, walks off
  ledges. It spawns facing away from the screen's last scroll direction. A ceiling sets Y speed 8. No slope speed.
  Walk frames change every 8 frames, from the global counter, only on the ground.
- **Stomp:** the player bounces (-64), the crumble sound (the brick-break sound), the stomp score chain. Then a timer
  table: crumbling 10 frames, the heap 255 + 6, the skull lifted 1, 2 and 1 px for 6 frames each, crumbling (pulling
  together) 10, standing 16, then it walks off facing the player: 315 frames. Collapsed it is harmless and a second
  stomp does nothing. There is no shake; the skull bob is the warning.
- **Kills:** a hammer, the star, a kicked or carried shell, also while collapsed. Immune to fireballs, the tail,
  blocks bumped from below; a slide hurts the player. A Tanooki statue only collapses it. Killed, it shows the
  crumbling picture upside down and falls off the screen.
- **Look:** 16 x 32 walking, 24 x 16 heap with the skull 8 px ahead; palette `$0F $30 $2C`. Box 13 x 8 at (1, 2) of
  the body.

### The port

- `DryBones`, `EnemyType.DRY_BONES`. Its pictures are 32 x 32 canvases centred on the body
  (`sprites/enemy/drybones/normal/`), so mirroring keeps the body in place and the skull goes ahead of it.
- It faces the closest player when it spawns, as the Koopa Troopa does; in the usual case that is the same.
- Not traced in the dasm: whether a conveyor carries it, and whether other walkers turn at a heap.

## The Wall Spike (SMB3-129)

### What the original does [research]

- Spike tiles are solid tiles that `Player_DoSpecialTiles` (dasm prg008.asm, `PRG008_BD73`) turns into a hurt: per
  tileset `SpikesEnable` gives the first of two spike tiles, and the check runs over `Level_Tile_Head`,
  `Level_Tile_GndL` and `Level_Tile_GndR` only (head and both feet, not the in-front probes). The hit is
  `Player_GetHurt`, so the star and the hurt flashing protect; the whole routine is skipped while `Player_Statue` is
  set, and a Kuribo's shoe is safe unless the head struck the spikes. The spiked-ceiling auto-scroll also tests the
  tile at the player's feet against the spikes (prg009, `PRG009_BDC9`).

### The port

- `LevelObjectTypeSingleTiled.WALL_SPIKE` ("Wall Spike (hurts)", no picture of its own: the tile's art is drawn), an
  instance of `WallSpikeLevelObject`: solid, and `getHurt()` on `onCollisionFromAbove`, `onCollisionFromBelow` and
  `onCollisionFromTheSide`. The side hurts too, on request ("when the player collides with it"), although the
  original checks the head and the feet only.
- `LevelScenePlayerRuntimeStateAware.getHurt()` is the hurt with no enemy behind it (`getHurtBy` now calls it), so
  `isHurtable()` decides: the star, the flashing after a hit, a transition, a pipe, a door or a warp trip protect.
  The Tanooki statue is not built yet, so it gives no immunity until it is.
- **Tests:** `WallSpikeLevelObjectTest`.
