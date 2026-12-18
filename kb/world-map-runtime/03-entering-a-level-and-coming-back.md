<!-- World map runtime -->
## 3. Entering a level and coming back

- **A** (the jump key, X) while the player stands asks to enter the Level on the cell
  (`WorldMapRun.findLevelAt`): an NPC's Level first, then the level tile's. A brother's Level is not entered with A:
  meeting him enters it (section 9). A Level counts only while its level
  tile or NPC is still on its cell and it has a level scene. No Level there: nothing happens. `WorldMapPlayer` publishes
  `WorldMapLevelEntryRequested`; the session handles it.
- **Entering** (`WorldMapTesterSession.onLevelEntryRequested`): the scene is read with `LevelSceneService.findById`.
  A scene no longer stored does nothing. Otherwise the map music stops, `LEVEL_START` plays (`SND_MAPENTERLEVEL`),
  the border closes in (`FadingEngine.closeTheBorder`, 49 ticks, `kb/screen-fades.md`, "The closing border"), the map
  node is taken down, and the scene runs from its start in the run's power-up with a fresh timer
  (`LevelRunStart(mode, true)`, `runLevelScene`). Then it fades in (`STANDARD`).
- **In the level** everything is as in Run Level: pipes, R to restart the level (from its own start, small).
- **Coming back**: `LevelCompleted` (the card taken and the exit played) or `PlayerDied` (the death music over) fades
  out, takes the level down (`leaveLevelScene`), returns the run from the level and builds the map again
  (`buildWorldMap`), then fades in. The player stands on the Level's cell, which never changed. A completed Level is
  cleared for the rest of the run, so it lets the player pass, and the player keeps the power-up the level ended with;
  a death brings the player back small and the Level still holds them. `TestSessionEventListener` sends both events to
  `onLevelCompleted(LevelCompleted)` / `onPlayerDied`, which restart the level by default, so Run Level is unchanged.
- **Who cleared it**: `LevelCompleted.collector` is the identity of the player who took the card
  (`LevelCompletion.tickExiting` reads the collecting player's `PlayerData`). The session hands it to
  `WorldMapRun.returnFromLevel(cleared, mode, clearer)`, which keeps it per Level (`levelClearers`; `null` when it is
  not known). A cleared numbered panel then flips over to that player's initial (section 12).
- **R on the map** does nothing; so does a level end that arrives while the map shows or a swap is under way.
- **C on the map** (a build key, `kb/engine-mode.md`) clears the uncleared Level under the standing player as if its
  card had been taken, without running the level.
