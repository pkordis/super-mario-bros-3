<!-- World map runtime -->
## 3. Entering a level and coming back

- **A** (the jump key, X) while the player stands asks to enter the Level on the cell
  (`WorldMapRun.findLevelAt`): an NPC's Level first, then the level tile's. A brother's Level is not entered with A:
  meeting him enters it (section 9). A Level counts only while its level
  tile or NPC is still on its cell and it has a level scene. No Level there: nothing happens. `WorldMapPlayer` publishes
  `WorldMapLevelEntryRequestedEvent`; the session handles it.
- **Entering** (`WorldMapTesterSession.onLevelEntryRequested`): the scene is read with `LevelSceneService.findById`.
  A scene no longer stored does nothing. Otherwise the map music stops, `LEVEL_START` plays (`SND_MAPENTERLEVEL`),
  the border closes in (`FadingEngine.closeTheBorder`, 49 ticks, `kb/screen-fades.md`, "The closing border"), the map
  node is taken down, and the scene runs from its start in the run's power-up with a fresh timer
  (`LevelRunStart(mode, true)`, `runLevelScene`). Then it fades in (`STANDARD`).
- **In the level** everything is as in Run Level: pipes, R to restart the level (from its own start, small).
- **A spade panel** plays the spade game instead of a scene, with the same entry and a fade back to the map, cleared
  whether won or lost (`kb/spade-game.md`).
- **Coming back**: `LevelCompletedEvent` (the card taken and the exit played) or `PlayerDiedEvent` (the death's end) fades
  out, takes the level down (`leaveLevelScene`), returns the run from the level and builds the map again
  (`buildWorldMap`), then fades in. The map fades in with the player on the Level's cell. A completed Level is
  cleared for the rest of the run, so it lets the player pass, and the player keeps the power-up the level ended with;
  a death brings the player back small, the Level still holds them, and they skid back to the last cleared Level
  (section 14, "The skid back after a death"). `TestSessionEventListener` sends both events to
  `onLevelCompleted(LevelCompletedEvent)` / `onPlayerDied`, which restart the level by default, so Run Level is unchanged.
- **Lives and the game over (SMB3-125)**: a death costs a life in the fade-out's callback, while the screen is black
  and before the map is built (`WorldMapTesterSession.returnToTheMap`), so the level shows N lives to its end and the
  map N - 1. A death while the lives already show 0 is the game over: `GameOverEvent` is published instead and the
  map is not built; the session handles it by stopping the engine, which closes the tester and returns to the editor.
  Dying while the lives show 1 comes back with 0. A clear changes nothing, and Run Level never counts lives.
  - The original (prg030): a death only raises `Level_ExitToMap` and `Map_ReturnStatus = 1` (`PRG029_D6FB`); the
    level loop fades out, and its death branch `PRG030_910C` sets `Map_Operation = 2` (the skid) and runs
    `DEC Player_Lives` (`$0736/$0737`). A `BMI` after it goes to the game over (`PRG030_9133`), so the test is "the
    lives were 0 before the death". New games start with 4. The original then shows GAME OVER with CONTINUE / END
    (`GameOver_Loop`, prg010, `MUS1_GAMEOVER`), which this project does not build.
- **Who cleared it**: `LevelCompletedEvent.collector` is the identity of the player who took the card
  (`LevelCompletion.tickExiting` reads the collecting player's `PlayerData`). The session hands it to
  `WorldMapRun.returnFromLevel(cleared, mode, clearer)`, which keeps it per Level (`levelClearers`; `null` when it is
  not known). A cleared numbered panel then flips over to that player's initial (section 12).
- **R on the map** does nothing; so does a level end that arrives while the map shows or a swap is under way.
- **C on the map** (a build key, `kb/engine-mode.md`) clears the uncleared Level under the standing player as if its
  card had been taken, without running the level.
