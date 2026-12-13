<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Project vocabulary (do not confuse — decided 2026-08)
- **Animator** (`QuestionBlockAnimator`, `RaccoonAnimator`, `BaseLevelScenePlayerAnimator`):
  PRESENTATION only — given entity state, pick the sprite frame / flip / rebuild the quad.
  Never put physics or motion simulation here.
- **`...Capable` mixins** (`LevelScenePlayerMoveCapable`, `...ActionCapable`): the player's
  behavior/physics.
- **`PopMotion` + `PopAnimation`** (`CoinPopAnimation`, `ScorePopupAnimation`): DETERMINISTIC,
  NON-INTERACTIVE, FIXED-LIFETIME visual FX. Motion is a PURE function `f(tick) -> offset`
  (`verticalOffsetAt` / `textureIndexAt`), dies at `durationTicks()`. Do NOT put interactive
  or stateful/integrative-motion entities here.
- **`LevelObject` / `AnimatableLevelObject`**: interactive world entities with collision.
- **`MotionManager`**: registry-discovered (`getBeansOfType`), ticked every fixed 60Hz sim
  step by `GameEngine.simpleUpdate`. Both pure-FX managers and entity managers implement it today.
