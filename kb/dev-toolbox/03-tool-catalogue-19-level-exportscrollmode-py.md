<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### level/export_scroll_mode.py

Tells which camera scroll mode (`ScrollMode`) one scene of an original level needs, and for `XY_TO_TIME_FUNCTION`
writes the camera timeline the editor imports. It reuses `export_level.py` (ROM build, emulator, level lookup).

```
python level/export_scroll_mode.py --level 1-4                  # XY_TO_TIME_FUNCTION (see below)
python level/export_scroll_mode.py --level 1-3 --scene alt      # World 1 coin heaven
python level/export_scroll_mode.py --level 1-1                  # PLAYER_DRIVEN
python level/export_scroll_mode.py --level W1A --objects W1AirshipO --tileset 10
```

| Option | Default | Notes |
|--------|---------|-------|
| `--level` / `--layout` | (one required) | As in `export_level.py` |
| `--objects`, `--tileset` | from the world map tables | Needed for airships (tileset 10), and for levels on a `Wn_LevelLayout_S2+` row, which `map_entry_for` does not read (3-6, 3-8, 5-6, 5-9, 6-7, W8 Tank 2) |
| `--scene` | `main` | `alt` takes the layout header's alternate layout and objects |
| `--start-y` | the level header's start | Vertical scroll when the auto-scroll starts |
| `--max-ticks` | 40000 | Safety cap, with a warning |
| `--output`, `--name`, `--dasm` | as in `export_level.py` | |

Writes `<name>_camera_timeline.json` only for `XY_TO_TIME_FUNCTION`: `{"entries": [{"tick", "x", "y"}, ...]}`, one
entry per tick on which the whole-pixel camera changes, first entry at tick 0, nothing else in the file. The project
holds the camera after the last entry. Exits with status 1 for scrollers it does not handle.

How it works:

1. Finds `OBJ_AUTOSCROLL` ($D3) in the scene's object list. None, or one on row `$60` (the 3-2 "water line" raster
   mode of `ObjAutoScroller_Init`, prg005), means `PLAYER_DRIVEN`.
2. Sets up the variables as `ObjAutoScroller_Init` does: select = row >> 4 into `Level_AScrlSelect`, limit selector
   = row & $0F, or'ed with $10 for select 1, `Level_AScrlVar = AScroll_HorizontalInitMove[selector]` (prg000).
   Only selects 0 and 1 are horizontal movement scripts; 2 (5-9 diagonal), 3 (spike ceiling), 4 (Boo room) and
   5 (3-8 floating) are rejected.
3. `Level_AScrlPosV` takes the vertical scroll the level starts with: `GamePlay_VStart` (prg030) indexed by the top
   3 bits of header byte 4. That is $EF (239, the bottom) for most levels, but $70 (112) for the World 1-6
   airships and 0 for the World 7 airship, the coin ship and 6-7. Assuming $EF everywhere makes the airship
   bobbing wrap past 255.
4. Calls `AutoScroll_Do` (prg009, with prg000 at $C000) once per tick. Camera x = `Level_AScrlPosHHi * 256 +
   Level_AScrlPosH`, y = `Level_AScrlPosV`. The run ends on the tick that executes `PRG009_BBFB`: the last command
   is over and the horizontal velocity is halted, then either everything halts or (airships, battleship, coin
   ship) the endless idle loop starts with `Level_AScrlMoveRepeat = $FF`.
5. Simulates each `X_AXIS_AUTO_*` mode as the project runs it (velocity +1/16 px every 4 ticks up to 4, 8 or 15,
   camera stops when its right edge meets the scene's end) and compares x tick for tick. The X mode is picked only
   if x matches on every tick, y never changes and the run ends with the camera's right edge on the scene's end.
   The summary names the closest X mode and the first tick it diverges.

Results (all horizontal scripts):

| Scene | Ticks | End x, y | Notes |
|-------|-------|----------|-------|
| 1-4, 3-6 | 3605 | 1795, 239 | Normal ramp, then overshoots the 8-screen end (1792) by 3 px |
| 5-6 | 3093 | 1539, 239 | Same, 3 px past 1536 |
| 6-2 | 4109 | 2047, 239 | Normal x, y goes up to 3 and back |
| 6-7 | 3605 | 1795, 1 | Starts at y 0, goes down to 238 and back |
| 7-4 water (`--level Plains/7-4 --scene alt`) | 5069 | 2303, 235 | x and y both vary |
| 1-3 coin heaven | 1469 | 727, 239 | Normal ramp, stops 41 px before the end |
| Airships W1-W7 | 2577-7121 | | Bob vertically; W4 uses the slow cruise; W6 also climbs and dives |
| W8 airship | 3021 | 2805, 239 | Fast cruise, y fixed, stops 11 px early |
| Battleship | 4609 | 2297, 235 | |
| Coin ship | 3081 | 768, 6 | Slow cruise, reaches the end, y bobs from 0 |
| Tank 1 / Tank 2 | 6061 / 4113 | 3023 / 2049, 239 | Tank 1 stops 49 px early, Tank 2 1 px late |

None of them is a pure X mode, so all are timelines. 1-4, 3-6, 5-6 and Tank 2 would be `X_AXIS_AUTO_NORMAL` but for
the 1-3 px overshoot.

**Repeat table off by one.** In prg009 the labels of `AScroll_MovementRepeat` drift from those of
`AScroll_Movement`: `ASMR_W6Airship` has 18 bytes and `ASM_W6Airship` 19, so every later script (5-6 onwards) reads
the repeat count one row further on than its label suggests. For example the coin heaven's `$60` command reads
`$01` (labelled `ASMR_CoinShip`), not `$8A`. With `$8A` (bit 7 set) its loop would never end; with `$01` it runs
once, which is why the coin heaven stops at x 727. The emulation uses the assembled bytes, so it gets this right.
Read the repeat tables by offset, never by label.

---
