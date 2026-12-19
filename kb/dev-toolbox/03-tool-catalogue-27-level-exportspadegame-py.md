<!-- Dev-Toolbox / Tool catalogue -->
### level/export_spade_game.py

Exports the pictures of the spade-panel bonus game from the game's own data: the bonus room for each player picture,
Toad, the empty instruction box, the instruction's missing font letters, and the roulette's strip and frame. Assembles
the ROM as `level/export_level.py` does and runs the game's code in its 6502 emulator: `LevelLoad_ByTileset` for the
room (tileset 15) with `World_Map_Power` and `Player_Current` preset, `Setup_PalData` for the colours,
`HostToad_DrawSprites`, `Roulette_DrawBorderSprites` and `Roulette_DrawXUpReward` for the sprites, and
`Reset_PPU_Clear_Nametables2` + `Roulette_DrawShapes` against a small PPU model for the roulette's name tables
(`Video_RoulBordAttr` is applied by the script).

```
python level/export_spade_game.py --resources ../src/main/resources
python level/export_spade_game.py --resources ../src/main/resources --verify ../captures/output/spade
```

| Option | Default | Notes |
|--------|---------|-------|
| `--resources` | (required) | Output root |
| `--verify` | (none) | Folder of `emulator/capture_spade_game.lua` captures: rebuilds each capture from the pictures and prints the pixels that differ |
| `--dasm` | `~/Projects/smb3dasm` | |

Writes `sprites/bonus/spade/room/` (`room_<suit>.png`, `room_<suit>_luigi.png`, `toad.png`,
`instruction_box.png`), `sprites/bonus/spade/roulette/` (`strip.png`, `frame.png`) and the letters of
`BonusGame_Spade_Text` that `font/dialog/` lacks (existing ones are compared and reported, never overwritten). The
"n UP" is compared with `sprites/object/card/lives_bonus/`; only a picture that differs is written, next to the
strip. Prints the screen positions, the bands and the slot centres.

Caveat: `Scene.render` reads the tile layout from the `$A000` page; for the bonus tilesets the script points it at
prg022, where `Tile_Layout_TS15_TS16_TS17` is (`TileLayoutPage_ByTileset` says 23 for them, wrongly). Numbers and
layout: `kb/sprites_extraction.md`, "The spade game".
