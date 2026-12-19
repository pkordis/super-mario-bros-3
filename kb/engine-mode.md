# Engine mode (BUILD and RUN)

`GameEngine.engineMode` (`GameEngineMode`) says whether the engine runs for building a game or for playing it. It
defaults to `RUN`. `TesterSession.start` sets `BUILD` before it starts the engine, so both the Level Scene Tester (Run
Level) and the World Map Tester run in `BUILD`. Nothing runs in `RUN` yet; it is meant for the game itself.

## The build keys

Some keys are there only to help build and test. `PlayerInputHandler` lists them in `BUILD_KEYS`, and `onAction` drops
their presses and releases unless `GameEngineMode.allowsBuildKeys()` (only `BUILD`). A dropped press never reaches
`isActive` or `consumePress` and publishes nothing.

| Key    | Mapping                              | What it does in `BUILD`                                                         |
|--------|--------------------------------------|---------------------------------------------------------------------------------|
| L      | `HANDLER_LAYER_TOGGLE`               | Moves the level player between the foreground and the background layer.         |
| Enter  | `HANDLER_SIZE_TOGGLE`                | Cycles the level player's power-up: small, Super, Fire, Raccoon, small.         |
| C      | `HANDLER_LEVEL_COMPLETE`             | On the world map, clears the Level under the player without playing it.         |
| Ctrl+1 | `HANDLER_GRANT_SUPER_MUSHROOM`       | On the world map, grants a Super Mushroom.                                       |
| Ctrl+2 | `HANDLER_GRANT_FIRE_FLOWER`          | On the world map, grants a Fire Flower.                                          |
| Ctrl+3 | `HANDLER_GRANT_SUPER_LEAF`           | On the world map, grants a Super Leaf.                                           |

R (restart the level) and 9 (frame capture) are not build keys: they work in both modes.

## Ctrl+1, Ctrl+2 and Ctrl+3 on the world map

jME's key triggers know no modifiers, so `HANDLER_CONTROL` maps both Ctrl keys, and `onAction` drops a press of a key
in `CONTROL_KEYS` (the three grants) unless Ctrl is held at that moment. In a level nothing reads them. On the map
`WorldMapPlayer` grants the item through the inventory, the item flying from the middle of the playfield into its
slot (`kb/inventory.md`, "Granting an item").

## C on the world map

`WorldMapPlayer` takes the press while the player stands and the map does not hold them (not during the world intro,
the sequence after a level, or while the inventory shows). It looks up the Level on the cell with
`WorldMapRun.findLevelAt`, the same as A does, skips a Level already cleared, and publishes
`WorldMapLevelCompletionRequestedEvent`.

`WorldMapTesterSession.onLevelCompletionRequested` then takes the same way back as a level whose card was taken
(`kb/world-map-runtime/03-entering-a-level-and-coming-back.md`, "Coming back"), without the level in between: it marks
the Level as entered (`WorldMapRun.enter`), stops the map music, fades out (`STANDARD`), takes the map node down and
calls `arriveOnTheMap(true, mode, clearer)`. The clearer is the map player's identity and the power-up is the one the
player has on the map. So the Level is cleared for the rest of the run, its clear effect plays (panel flip, poof or
rubble), a brother whose Level it was is beaten, and the brothers march unless the Level keeps the turn.

What C does not do: it adds no card to the status bar, pays no time bonus or lives, and gives no Toad House treasure.
Those belong to the level itself.
