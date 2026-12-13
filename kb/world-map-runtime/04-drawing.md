<!-- World map runtime -->
## 4. Drawing

- **Layers**: every layer, bottom to top, shown or hidden in the editor, each baked once into a map-sized texture at
  its layer's z. Paths and Levels has the Level numbers drawn over its numbered level tiles with
  `LevelNumberOverlay`, as the editor grid does (`kb/world-map-editor.md`, "The level number"); a cleared numbered
  panel that has flipped gets its `ClearedPanel` picture instead (section 12).
- **NPCs**: the stamp tiles of the NPCs that never move drawn at their placements into one more texture, half a layer
  step above Active Map Objects. The brothers are not in it; each has a sprite of its own at the same height (section 9).
- **The camera** follows a target at the centre of the player's cell on both axes (no scroll window, `kb/camera.md`),
  clamped to the map widened by the frame's margins (section 10). `WorldMapPlayer.updateInCameraState` clears the
  level's scroll models, which a level leaves set.
- **The player sprite** (`WorldMapPlayer`): `sprites/player/mario/map/<shrunk,normal,raccoon,tanooki>/frame_0..1.png`,
  picked by the power-up. Small is 16 x 16; the others are 16 x 32 and stand on the cell with their upper half on the
  cell above. The frame flips every 8 ticks (the original uses `Counter_1 & 8`).

### The sprites' source

`Map_DrawPlayer` (prg010) builds the sprite from `Map_Power_Pats_F1` / `_F2` and `Map_Power_Attrib_F1` / `_F2`, four
8x16 sprites (upper left, upper right, lower left, lower right). Pattern `$27` hides the upper pair, so small Mario
is only the lower 16 x 16. While the map shows, the sprite banks are `$20` to `$23` (prg030, "Load world map
graphics"), so patterns `$00-$3F` are in `CHR/chr032`, `$80-$BF` in `chr034` and `$C0-$FF` in `chr035`. An 8x16
sprite of pattern P is tile `P & $FE` over tile `P | 1`.

| Power-up | Frame 1 (UL, UR, LL, LR) | Frame 2 | Colour 1 |
|---|---|---|---|
| Small | `$27 $27 $2D $2F` | `$27 $27 $2F $2D`, lower pair flipped | `$16` |
| Super | `$B1 $B1 $B3 $B7` | `$B1 $B1 $B7 $B3`, lower pair flipped | `$16` |
| Raccoon | `$B9 $B9 $B3 $B7` | `$B9 $B9 $B7 $B3`, lower pair flipped | `$16` |
| Tanooki | `$AD $AD $C1 $C1` | `$BD $BD $C3 $C3` | `$17` |

The upper right is always the upper left flipped. Colours: sprite palette 0 of the map (`PalSet_Maps`, prg027:
`$16 $36 $0F`), with colour 1 patched per power-up (`Map_PostJC_PUpPP1`, prg010). The RGB values are those of the
level Mario sprites: `$16` (181, 49, 32), `$36` (255, 204, 197), `$0F` black; `$17` (153, 78, 0).
