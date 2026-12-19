<!-- World map runtime -->
## 13. The status bar on the map (SMB3-110)

- The P-meter is emptied each time the map is built (`PlayerData.resetPowerMeter`, with `PlayerPowerLostEvent` if it was
  full, which stops the [P] sound): the level completion freezes the meter until the level ends (`kb/level-completion.md`,
  SMB3-49), and the map always shows it empty.
- The timer is cleared as before, and the HUD draws it as 000 on the map: `HeadsUpDisplay.isTimerAlwaysShown` is true
  in `WORLD_MAP`, so `HeadsUpDisplayRenderer` draws the (zero) time even though no clock runs.
- **The world** (SMB3-111): `buildWorldMap` sets `PlayerData.world` to `WorldMapRun.worldNumberOr(world)`, the map's
  number (`kb/world-map-editor.md`, section 6), so the intro card and the status bar show it; a map stored before it had
  one (number 0) leaves the world as it was. The world carries into the levels entered from the map.
