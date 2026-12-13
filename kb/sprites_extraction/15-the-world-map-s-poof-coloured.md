<!-- Sprite Extraction — Knowledge Base -->
## 15. The world map's poof, coloured initials and rubble (SMB3-111)

Banks as in section 12: background `$00-$7F` from the animated pages (`chr020` / `chr021` on page 20), `$80-$BF`
`chr022`, `$C0-$FF` `chr023`; sprites `chr032` to `chr035`, 64 patterns each. Background tiles are opaque (index 0 is
`$0F` black); white `$30` is written (255, 255, 255), as in the files already extracted (Mesen's `$30` is FFFEFF).

| Output | Source |
|---|---|
| `sprites/map/level/cleared/<colour>/m.png`, `l.png` | `Map_PanelCompletePats` `$88 $89 $8A $8B` and `$DC $DD $DE $DF` (UL, LL, UR, LR), in World 1's background palette 1 (`orange`: `$0F $36 $27 $37`), 2 (`green`: `$0F $21 $2A $37`) or 3 (`red`: `$0F $30 $16 $37`), `PalSet_Maps` (prg027). Re-cut in palette 0 they match the existing `cleared/m.png` and `l.png` pixel for pixel. |
| `sprites/map/level/cleared/<colour>/rubble.png` | `Map_PanelCompletePats` `$68 $BB $69 $BD` (UL, LL, UR, LR) in the same three palettes. `$68` and `$69` are in the animated half, but the four pages (20, 112, 114, 116) hold the same tiles there. The original only has the orange (`TILE_FORTRUBBLE`) and red (`TILE_ALTRUBBLE`) ones; green is there for a green fortress tile. |
| `sprites/map/level/poof/frame_0..4.png` | `Map_ClearLevelFXPatterns` pairs `$45 $47`, `$49 $31`, `$49 $35`, `$49 $39`, `$49 $41` (the first used for two steps), sprite palette 3 (`$30 $16 $0F`), index 0 transparent: 32 x 32, top row A, B, B mirrored, A mirrored, the bottom row the top flipped vertically (`Map_DrawClearLevelPoof`). A white cloud shrinking to scattered dots; only white is used. |

The script (`extract_clear_effects.py`, Python + Pillow, reusing `read_tile` and `flip` from
`image/extract_chr_sprite.py`) lived in the temp folder; nothing was written to the dasm project.
