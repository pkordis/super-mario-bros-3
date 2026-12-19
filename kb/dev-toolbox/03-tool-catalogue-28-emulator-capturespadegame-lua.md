<!-- Dev-Toolbox / Tool catalogue -->
### emulator/capture_spade_game.lua

A Mesen Lua script that captures the original spade-panel bonus game with no one at the controls, in Mesen's
headless test runner. It boots a 1-player game, writes the current player's map position onto World 1's spade panel
(`World_Map_Y` `$60`, `World_Map_X` `$80`, map row 4, column 8), sets `World_Map_Power` and `Player_Current`, and
presses A. It saves the room once Toad's text is written, then holds the roulette's bands at chosen positions
(`Roulette_Speed` 0, `Roulette_Pos` / `PosHi` written every frame) and forces each reward (`Roulette_RunState` 4,
`Roulette_Lives` 2, 3 and 5).

```powershell
$env:SPADE_OUT = "C:/Users/pkordis/Projects/super-mario-bros-3/captures/output/spade/small/"
$env:SPADE_POWER = "0"; $env:SPADE_PLAYER = "0"
Start-Process C:\Users\pkordis\Desktop\Mesen.exe -ArgumentList "--testrunner","C:\Users\pkordis\nes\smb3.nes","<path>/capture_spade_game.lua" -Wait
```

| Variable | Default | Notes |
|----------|---------|-------|
| `SPADE_OUT` | `%TEMP%/spade/` | Output folder, trailing slash |
| `SPADE_POWER` | 0 | `World_Map_Power`: 0 small, 1 big, 3 raccoon |
| `SPADE_PLAYER` | 0 | 1 for Luigi (only his map position is moved: both players on one spot start a 2P Vs battle) |
| `SPADE_DEBUG` | unset | A screenshot and a log line every 100 frames |

Writes `room.png`, `roulette_<hold>.png` (`s000`, `s128`, ..., `bands` = 0/170/340, `bands2` = 256/64/448, `edge`),
`reward_<n>.png`, `room_ppu.txt` / `roulette_ppu.txt` / `reward_ppu.txt` (name tables `$2000-$2FFF`, palette, OAM,
scroll) and `log.txt`. Screenshots are 256 x 240 (y = scanline). The exit code is 1 if a phase times out.

- Tested with Mesen 0.9.9 (Mesen 1); Mesen 2's memory-type names and `setInput` argument order are used when present,
  untested. The run is deterministic: the map is ready on frame 900, the room's text by frame 1244.
- Mesen's script I/O access must be allowed (it was on in the test runner here).
- `level/export_spade_game.py --verify` compares these captures with the exported pictures.
