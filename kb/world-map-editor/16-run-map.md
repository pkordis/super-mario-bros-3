<!-- World map editor -->
## 16. Run Map (SMB3-107)
`map.toolbar.WorldMapTestRunTarget` (label "Run Map") is the Run button's target for a map tab, and Map > Test World
Map (`menu.TestWorldMapMenuItem`, Ctrl+Alt+F9, disabled without a map tab) calls it too.

- **The check first.** `WorldMapStartTileCheck` (section 13): no Start tile, or several, shows the error and nothing
  starts.
- **What runs** is the map as the tab holds it, saved or not (`toWorldMap()`), with the tab's Levels and the NPCs
  whose stamp is still stored (`findStampOf`). The player starts on the Start tile. The run does not change the tab,
  and nothing of the run is stored.
- **The session**, `map.tester.WorldMapTesterSession`, opens a "World Map Tester" tab and the debugger panel, as Run
  Level does. Walking, entering Levels and coming back are in `kb/world-map-runtime.md`.
