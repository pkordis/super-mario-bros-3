<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The kill chain: `Score_Get100PlusPts` is a ladder, not a doubling

`A = tally; A += 5`, indexing `ScoreAdd_L/H` (`prg000.asm:699`, `prg007.asm:2122`). Entry 5 is 100 points,
so the ladder is **100 / 200 / 400 / 800 / 1000 / 2000 / 4000 / 8000 / 1-up** — doubling *except* at the
1000 step, which is why `Reward.forKillTally` is a transcribed table and not `100 × 2^tally`. Two caps,
both in the ROM: `Kill_Tally` is held at 8 (`prg007.asm:2155-2161`) and the score index is clamped at
`$0D` (`:2174-2178`).

`Objects_KillTally: .ds 5` (`smb3.asm:1784`) is allocated for object slots 0-4 only. That is a RAM budget
with no analogue here, so the tally lives on the object and every object has one.

**Known gap, worth its own ticket:** an enemy kill's `Reward` only ever becomes a *caption*.
`EnemyMotionManager.postCollision` spawns a `ScorePopupAnimation` and never calls
`PlayerData.add(reward.getData())`, which predates this ticket — stomping a Goomba has always shown "100"
and added nothing. So the chain's escalation is visible and correct, and the 1-up at the top of a long
chain awards no life, for the same pre-existing reason. Fixing it touches every enemy, not just this one.
