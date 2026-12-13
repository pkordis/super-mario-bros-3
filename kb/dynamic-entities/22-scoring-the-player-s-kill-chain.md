<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Scoring: the player's kill chain, and where points actually land (2026-10)

### A kill's award is given in a *later* pass than the kill

The ROM splits it. The kill calls `Score_PopUp`, which only **queues** the value into `Scores_Value`;
`Scores_GiveAndDraw` (`prg007.asm:2154-2189`) later walks that queue, *giving the points and drawing the
sprite* in one sweep. `EnemyMotionManager.postCollision()` is that sweep, which is why it does both:

```java
instance.setPendingScoreReward(null);
instance.getGameEngine().getPlayerData().add(reward.getData());
spawnScorePopupFor(instance, reward);
```

For a long time it only did the second half, so **every enemy kill was purely cosmetic** — a caption rose
and the scoreline never moved. The reward objects (coin, mushroom, leaf, brick) were never affected,
because they credit from their own `onCollisionWith` and only use the managers for the caption.

Two things to keep in mind if this is ever touched:

- **`add(Reward.Data)`, not `addPoints(...getPoints())`.** The top of the kill ladder is `ONE_UP`, which
  carries a life and no points (`prg007.asm:2135` — the 1-up's own `ScoreAdd` entry is `$00`), so
  crediting points alone silently swallows the reward a long chain exists to earn. `SuperLeaf` had the
  same latent bug and was switched over at the same time.
- **The score comes off `GameEngine`, not off a player.** A kill need not involve one: a kicked shell goes
  on scoring after the player has walked away, and has no player in hand to ask. There is a single shared
  `PlayerData`, which is also the instance the HUD renders from — so nothing has to notify the HUD. Its
  `PlayerData.State` snapshot already diffs score and lives every frame.

### `Kill_Tally` is per **jump**, not per level — and it is the player's, not the shell's

The ROM's own symbol table says it: "a counter that increases with each successful hit of an object
**without touching the ground**" (`smb3.asm:1782`). Both ground-contact sites zero it in the same breath
as `Player_InAir` and `Player_YVel` (`prg008.asm:4648-4651` and `:5937-5940`), and that triple is
`PlayerRuntimeState.stop()` plus the `position.setDY(0)` beside its single call site in
`StaticEnvironmentCollisionGrid` — so the reset lives in `stop()`.

Consequence, and the thing to actually remember: **two Goombas stomped on one bounce pay 100 then 200;
land between them and the second pays 100 again.** It is not a running total.

This is the counterpart of the per-shell `Objects_KillTally` that SMB3-10 gave a rolling shell. Both now
exist and are deliberately separate: one chain per player ended by landing, one chain per shell ended by
the shell dying. They share only `Reward.forKillTally(int)`, the ladder (whose 800 → **1000** step is why
it is a transcribed table and not `100 × 2^n`).

### Stomps advance the chain; a tail strike does not

| Event | Reads | Advances | dasm |
|---|---|---|---|
| Stomp an ordinary enemy | yes | yes | `LDA Kill_Tally / INC Kill_Tally` @ `PRG000_D2E4` |
| Stomp a resting shell | yes | yes | same pair, `prg000.asm:3927-3928` |
| Tail strike / bouncer | yes | **no** | `Enemy_Kill`, `prg000.asm:6018-6019` — no `INC` |
| Rolling shell's victims | — | the *shell's* own tally | `Objects_KillTally` |
| Wall crush, carry contact | flat 100 | no | `A = 0` into `Score_Get100PlusPts` |

Hence the two helpers on `LevelScenePlayerRuntimeStateAware`: `nextKillChainReward()` for a stomp and
`killChainRewardWithoutAdvancing()` for a tail strike. Whack three Goombas with the tail in one jump and
all three pay the same.

Both caps are the ROM's, and both are already in `Reward`: `Kill_Tally` is held at `8`
(`prg007.asm:2155-2161`) and the resulting score index is clamped at `$0D`, the 1-up
(`prg007.asm:2174-2178`). `nextKillTally()` saturates for the same reason rather than letting an `int`
climb.

Two ROM resets have **no counterpart**, both for want of the feature: entering water, and flying on a
P-Wing — "P-Wing does not net you 1-ups" (`prg007.asm:1540` and `:1550`).

### A note on which enemies pay at all

A kicked or carried shell's victim awards nothing: the ROM pays the **striker's** slot, so the shell banks
it and the Goomba dies for free. And a tail strike on a Koopa Troopa pays nothing either — `OA3_DIESHELLED`
diverts it past the scoring branch at `prg000.asm:6010-6019`, which is the same attribute that makes a
troopa shell rather than die. Neither is an omission.

---
