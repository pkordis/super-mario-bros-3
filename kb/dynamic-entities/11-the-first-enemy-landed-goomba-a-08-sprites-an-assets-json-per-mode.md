<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Sprites: an `assets.json` per mode, exactly like the player's suits
Enemy sprites are **not** injected as `@Value` image resources (a first attempt did that and was
wrong). They follow the player's arrangement, because an enemy has modes the way a player has suits:

```
sprites/enemy/<enemy>/<mode>/assets.json      # e.g. sprites/enemy/goomba/normal/
{ "walk": ["goomba_left.png", "goomba_right.png"] }
```

- **Folder = mode.** Modes are declared **per enemy family** behind the shared `EnemyMode` interface,
  which is all the generic machinery needs (the sprite folder). `EnemyLevelObject.getMode()` selects the
  folder, and `EnemyAnimator`'s cache is keyed by it, so a new mode is a new folder and nothing else.
  The whole Goomba family shares one `GoombaMode` (`NORMAL`/`RED`): the enum names only the leaf folder,
  while the root comes from each animator's own `framesPath` (`goomba` vs `paragoomba`), so there is
  nothing left for a per-entity copy to say. It is also what makes the stomp handover type-safe — a
  de-winged Para-Goomba passes its mode to the replacement `Goomba`, which used to work only because two
  separate enums happened to spell their constants alike (**SIMPLIFIED 2026-10**: `ParaGoombaMode` was a
  byte-identical duplicate and is gone).
  > **CORRECTED 2026-10 (SMB3-4).** This section used to claim that "a winged Goomba is a new mode
  > constant + a new sprite folder, not a new entity class", on the grounds that `$72`, `$73`, `$74` and
  > `$7C` all enter `ObjInit_GroundTroop`. **The shared init is the only thing they share.** `$73` has
  > its own per-frame handler `ObjNorm_ParaGoomba` (`prg004.asm:3011`), wholly separate from
  > `ObjNorm_GroundTroop`, and its own draw `ParaGoomba_Draw` (`:3130`) which adds two hardware sprites
  > on top of the Goomba body. A winged Goomba is therefore **its own entity class** — see the
  > Para-Goomba section below. Mode constants are for palettes (`NORMAL` / `RED`), not for behaviour.
- **Mode travels as a placement attribute.** `EnemyType` has one constant per *placeable variant*
  (`PARA_GOOMBA_NORMAL`, `PARA_GOOMBA_RED`) carrying the `EnemyMode`; `EnemySpawner` writes it as the single
  `EnemyMode.MODE_ATTRIBUTE` (`"mode"`) entry of the `LevelObjectData` it hands to `configure`. Every
  enemy must therefore override `configure` to consume it, or `LevelObject`'s default warns and discards.
- **JSON key = action.** `walk` now; `flyFrameTextures` / `squashedTexture` when those
  land. A record component per action, named to match the key — no loader changes either way.
- **Parsing is shared.** `PlayerAnimatorAssetsLoader` was generalised into
  `model/game/asset/loader/AnimatorAssetsLoader` (+ the `AnimatorAssets` marker that both
  `PlayerAnimatorAssets` and `EnemyAnimatorAssets` extend); the player loader now just supplies its own
  context and delegates. Do NOT write a second Jackson mapper.
