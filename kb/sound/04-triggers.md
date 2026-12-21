<!-- Sound -->
## Triggers

The mapping (SMB3-68) is a best guess from the file titles; tune it here and in the code together.

| Sound | Where | Condition |
|---|---|---|
| `JUMP` | `LevelScenePlayerMoveCapable.handleVerticalMovement` | A jump press that starts a jump from the ground. |
| `TAIL_WAG` | same method; `LevelScenePlayerActionCapable.handleTailAttack` | A mid-air press that wags the tail; a B press that starts a tail swipe. Only on a silent `LEVEL_1` channel (see the channel rules above). (`TWIRL` belongs to the world map and is not played in a level.) |
| `SKID` | `LevelScenePlayerRuntimeStateAware.refinePlayerState` | Every tick the movement is set to `SKIDDING` (on the ground, at least `PLAYER_SKID_VELOCITY_THRESHOLD` = 2/16 px per tick, holding the opposite direction only). It plays through (see the channel rules), so it repeats back to back while the skid lasts. |
| `ENEMY_STOMP` | `onCollisionFromAbove` of `Goomba`, `ParaGoomba`, `KoopaParaTroopa`, `KoopaTroopa` | Every stomp that bounces the player, including one that stops a kicked shell. |
| `KOOPA_SHELL` | `KoopaTroopaShellCapabilities.onKicked` | Every kick: on release, on contact, and the stomp on a resting shell (`kickWithoutPose`). Not when the kick crushes the shell; `crushUpward` plays it instead. |
| `KOOPA_SHELL` | `onKickedInto`, `onKilledByCarryContact`, each enemy's `onTailAttack`, `KoopaTroopa.onBumpedFromBelow`, `Goomba.onBumpedFromBelow` | One per enemy killed by a kicked shell, a carried shell or the tail, a Koopa flipped by a bumped block, and a Goomba killed by one (SMB3-82; the original plays nothing for the bump kill, this follows the Koopa's). A ParaGoomba or KoopaParaTroopa delegates to its replacement, which plays it. |
| `BLOCK` | `Block.onCollisionFromBelow`, `BreakableBrickCapabilities.hitBrickFromBelow` | The head bounces a block: a note block, a block with a reward, or a brick a small player bumps (SMB3-131). A plain solid tile, an empty block, a wood block or a moving area overhead is silent, as in the original, which plays the bump only for a bump block that responds. A brick broken plays only `BREAKING_BLOCK`. The reward sounds play on top. A super leaf and a P-switch have no sound of their own, so this bump is theirs. |
| `BLOCK` | `KoopaTroopaShellCapabilities.bumpOffBlocks` | A kicked shell rebounds off a wall (and so bumps any leaf out of the block it hits). |
| `BREAKING_BLOCK` | `BreakableBrickCapabilities.smashBrick` | Any brick broken. |
| `COIN` (+ `ONE_UP`) | `Coin.onCollisionWith`, `Block.onPlayerOverlap`, `Block.onCoinDispensed`, `CoinRewardMotionManager.spawnPoppedOutCoin` | Every coin. `PlayerData.addCoin()` returns true for the 100th, which also plays `ONE_UP`. The block coin plays outside the `whenCompleteAsync` callback, which runs on a pool thread. |
| `POWER_UP_BLOCK` | `RewardDispensingLevelObject.onSuperMushroomDispensed` | A mushroom (growing or 1-up, including the mushroom a leaf block gives a small player) comes out of a block. Not a leaf or a P-switch: `onSuperLeafDispensed` and `Block.onSwitchBlockDispensed` play nothing, and both are heard as the `BLOCK` bump. |
| `POWER_UP` / `TANOOKI` / `ONE_UP` | `LevelScenePlayer.onRewardConsumption` | `ONE_UP` for a 1-up mushroom, `TANOOKI` for the poof into a raccoon, `POWER_UP` otherwise (grow, the flash into Fire Mario, points only). |
| `POWER_UP_BLOCK` | `RewardDispensingLevelObject.onFireFlowerDispensed` | A Fire Flower comes out of a block (SMB3-124). |
| `FIREBALL` | `LevelScenePlayerActionCapable.throwFireball` | Fire Mario throws a fireball (SMB3-124; `kb/fire-suit.md`). |
| `BLOCK` | `PlayerFireballMotionManager`, `PlayerFireball.strikeObjects` | A player fireball absorbed by the world, or poofed by a fire-immune object (a power-up). |
| `KOOPA_SHELL` | `PlayerFireball.strikeObjects` | A player fireball kills an enemy. |
| `TANOOKI` / `POWER_DOWN` | `LevelScenePlayerRuntimeStateAware.getHurtBy` | Suit lost / shrink. |
| `POWER_UP` / `TANOOKI` | `WorldMapPlayer.useSelectedItem` | A power-up used from the inventory on the map: the item's `useSound` (`POWER_UP` for the Mushroom and the Fire Flower, `TANOOKI` for the Leaf). The panel's close after the puff is silent. |
| `INVENTORY_FLIP` | `WorldMapPlayer.handleInventory`, `beginGrant`; `ToadHouseVisit` | The run key flipping the panel on the map, a grant build key opening it, a chest opening it. The panel's close after a grant is silent. |
| `POWER_DOWN` | `beginPipeEntry`, `beginPipeExit` | Into a pipe, and out of one when there is an exit to play (not for an erased pipe). |
| `CANNONBALL` | `SwitchBlock.onCollisionFromAbove` | The P-switch press ("Wham!"). |
| `CASINO_BEEP` | `LevelCompletion.stepTheTimeBonus` | Each time-bonus step. |
| `ONE_UP` | `EnemyMotionManager.postCollision`, `CoinRewardMotionManager.landPoppedOutCoin` | A kill-chain reward that carries a life. |
| `ONE_UP` | `LivesBonus.payOut` | Each life three cards pay out at the level's end (SMB3-48), the next one 48 ticks later, the 1-up sound's length. |
| `POWER_ON` (looped) | `PowerMeterSound` | Looped while the P-meter is full (the HUD's [P] flashes) and gameplay is not halted; stopped otherwise. A halt (death, pipe, suit change, blocking fade) silences it with the meter still full. It follows `PlayerPowerReachedEvent` / `PlayerPowerLostEvent` and `GameplayHaltedEvent` / `GameplayResumedEvent`. The card touch mutes it (SMB3-49), though the frozen meter stays full. |

**From the card touch to the level's end** (SMB3-49) only the course-clear jingle and the `CASINO_BEEP` steps are
heard, and from the lives payout on (SMB3-48) the `ONE_UP` of each life too (`muteEffectsExcept(CASINO_BEEP, ONE_UP)`):
every other effect is muted (`SoundPlayer.muteEffectsExcept`), the P ringing and the coins of the touch's
sweep included. This follows the original game as observed by the developer; dasm alone suggests the ringing would
go on over the jingle until the meter drained.

Not played: the skid (no file), the Venus Fire Trap's spit and picking up a shell (silent on
purpose), and everything belonging to features not built yet (pause, vines, most of the map, ...). The
world map's first sounds (SMB3-107): `WorldMapPlayer` plays `MOVE_CURSOR` as a step starts and `BLOCK` for a direction
pressed where no step can be taken (the original's `SND_MAPPATHMOVE` and `SND_PLAYERBUMP`), and
`WorldMapTesterSession` plays `LEVEL_START` (`SND_MAPENTERLEVEL`) on entering a Level; see
`kb/world-map-runtime.md`, section 5. A tail strike on
a block plays no bump (only `TAIL_WAG` at the swing's start), unlike the head; so a leaf or a P-switch knocked out
by the tail is silent. Adding a bump there must not go through `Block.onTailAttack`, which the kicked shell also reaches (through
`resolveTailAttack`) after playing its own `BLOCK`.

**The P-meter events.** `LevelScenePlayerDataAware` publishes `PlayerPowerReachedEvent` when the meter steps from 6 to 7
and `PlayerPowerLostEvent` when a full meter drains a step or is emptied as its flight ends. `GameEngine.buildLevel`
publishes `PlayerPowerLostEvent` too when a fresh start (`LevelRunStart.FRESH`) empties a full meter
(`PlayerData.resetPowerMeter()` returns whether it was full), so a death at full power leaves no loop behind. A pipe
trip keeps the charge, and the loop resumes on the `GameplayResumedEvent` after the exit. `GameEngine` publishes
`GameplayHaltedEvent` / `GameplayResumedEvent` on the tick `isGameplayHalted()` changes (`announceHaltChange`, in the level
branch of the tick, after the players have moved).

**How the sound player is reached.** Through `SoundPlayerAware.getSoundPlayer()`, a default method that returns
`getBean(SoundPlayer.class)`. `SoundPlayer` is a `@Singleton`, so `StaticBeanFactory` serves it from its singleton
cache after the first call: no class holds a sound player field. `SoundPlayerAware` is extended by the most base
types that play sounds, so nothing declares it directly any more:

- `GameEngineAware`: every level object (blocks, coins, the P-switch, every enemy), `LevelScenePlayer` and
  `LevelCompletion`.
- `MotionManager`: `CoinRewardMotionManager` and the enemy motion managers.
- `Player`: `WorldMapPlayer`, which reaches neither of the other two.

`LevelMusic` and `PowerMeterSound` are the exception: they are built with their `SoundPlayer` (constructor
injection), which their tests hand a mock.

The head bump is played by `LevelScenePlayer`, right after its collision pass, when `runtimeState.isHitCeiling()`
is set. The collision grid plays nothing.

**Tests.** The sound player is looked up on every call, so a test must hand out the same mock every time:
`staticBeanFactory.when(() -> getBean(SoundPlayer.class)).thenReturn(soundPlayer)`, or a default answer that returns
one shared `soundPlayer` for `SoundPlayer.class` (a default answer of `mock(type)` would give each call a new mock,
and `verify(x.getSoundPlayer())` would check one that never played). A `mockStatic` without a default answer returns
`null`, which NPEs on the first sound. Verify on the object (`verify(goomba.getSoundPlayer()).play(ENEMY_STOMP)`) or
on the shared mock. A mocked `LevelScenePlayer` needs a `getSoundPlayer()` stub only when the test runs the player's
own code, such as `getHurtBy` or `handleVerticalMovement`.

### The skid (SMB3-78)

- **dasm.** `prg008.asm` (around `PRG008_AE58`) queues `SND_LEVELSKID` into `Sound_QLevel2` on every frame the skid
  frame is shown: on the ground, not in water, `Player_XVel` outside -1..1 and the opposite direction held. The sound
  (`SndLev2_Skid` / `SndLev2_SkidCont`, `prg028.asm`) is a 6-frame triangle sweep through `SndLev2_SkidTFreq`. While
  it sounds `Sound_PlayLevel2` ignores the queue and continues it, so the per-frame request never restarts it, and
  the next frame after its end starts it again: a skid of N frames plays it about N / 6 times back to back. The world
  map queues the same sound for its slide-back (`prg011.asm`, `Map_Skid_Counter`), and the 2P Vs mode for its skid
  frame (`prg009.asm`).
- **The file.** `twirl.ogg` decoded with jME is 1126.2 ms: 16.3 ms of silence, one burst from 16.3 to 121.9 ms
  (105.6 ms, peak -9.4 dB), then silence. Frame by frame (zero crossings over 1/60 s) the burst alternates about
  780, 840, 720, 840 and 780 Hz and dies in the sixth frame, the pattern of `SndLev2_SkidTFreq` (triangle periods 75,
  67, 74, 66, 73, 71: 736, 822, 746, 835, 756 and 777 Hz). So the twirl is the skid, one burst, and `skid.ogg` is a
  plain copy: `SoundEffectTrimmer` cuts the silences at load, leaving about 106 ms, 6.3 frames.
- **In the code.** `SoundEffect.SKID` on `LEVEL_2` with `PLAYS_THROUGH`, played from `refinePlayerState` wherever the
  movement becomes `SKIDDING`. The original's water exclusion does not apply yet: there is no water.
- **On the map (SMB3-125).** The skid back after a death loops `SKID` for its 32 ticks (`WorldMapSkidSound`), so
  the bursts follow each other with no gap, as the original's slide-back. Asking for it on every tick, as in a level,
  left audible gaps between the bursts (`kb/world-map-runtime.md`, section 14).
