<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Bean wiring pattern
- Entity: `@Prototype @Getter @RequiredArgsConstructor`, final ctor fields (`GameEngine`,
  `Offset`, `LevelScenePlayer`), `@Value` `ImageResource`, `@PostConstruct init()`. Create via
  `getBean(SuperLeaf.class, gameEngine, offset, player)` (varargs positional; prototype = not cached).
- Manager: `@Singleton @RequiredArgsConstructor implements AnimationManager`; `update()` loop:
  `tick(); if (!expired && intersectsPlayer()) onCollisionWith(player); if (expired) { detach(); remove(); }`.
- Dispensing: `RewardDispensingLevelObject.dispenseReward` switches on `getReward()` (`ItemType`);
  add a `case` + default `onXDispensed()` that calls `getBean(Manager).spawn(player, getOffset())`.
