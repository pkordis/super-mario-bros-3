# Sound

Sound is pre-recorded `.ogg` files played through jME's own audio (OpenAL, `jme3-lwjgl3`), decoded by
`jme3-jogg`. This replaced the abandoned plan to emulate the APU and port the sound engine (SMB3-51 and its
children, closed as won't do). First wired in SMB3-67.

## Files

- `src/main/resources/sound/music/` (32 files): the songs plus the short jingles (hurry up, course clear,
  player down, ...). `MusicTrack` has one constant per file. Each constant also has a label, whether it loops, and a
  `GameContext`: the eight world map songs are `WORLD_*` constants (`WORLD_1_GRASS_LAND`, ...) in `WORLD_MAP`; the
  file names stay `grass_land.ogg` and so on. `WARP_ZONE` is in `WORLD_MAP` too since SMB3-77: it is only heard on the
  warp zone map, so the editor no longer offers it as a scene's music. Every other track is in `LEVEL_SCENE`.
- `src/main/resources/sound/music/faster/` (12 files, SMB3-77): the faster versions played once a level is hurried,
  each named like its original. `MusicTrack.isFaster()` marks the tracks that have one and `getFasterPath()` points
  into this folder. See "Faster music after Hurry Up" below.
- `src/main/resources/sound/effects/` (33 files). `SoundEffect` has one constant per file. `power_on.ogg` and
  `tail_wag.ogg` were added by the developer after SMB3-67, outside the numbered download. `twirl.ogg` is the world
  map's sound (`WORLD_MAP`); the raccoon's tail plays `tail_wag.ogg`. `skid.ogg` (SMB3-78) is a byte-for-byte copy of
  `twirl.ogg`: the twirl is the original's skid sound (see "The skid" below). `inventory_flip.ogg` (SMB3-111) is
  rendered, not recorded: see "The inventory flip" below.
- Source: the developer's download in `~/Desktop/SMB3_resources/sounds`, named `NN - Koji Kondo - <Title>.ogg`.
  The rename table (track number to file name) is in the SMB3-67 description. Tracks 01-32 are music, 33-60 effects.
- `SoundAssetsTest` keeps the enums and the folders one to one.

What the files are (measured in SMB3-67):

- All 60 are Ogg **Vorbis**, stereo, 44 100 Hz. jME cannot decode Opus, so any file added later must be Vorbis too.
- The songs are 180 s each; the jingles 3.8-7.4 s.

### Trailing silence in the jingles (SMB3-73)

Every jingle but `hurry_up.ogg` was recorded with about 1 s of silence after the tune (measured on jME's decode with
`analyze_waveform.py`; every file also starts with 15 ms of lead-in):

| File | Length | Sound until (-70 dBFS) | Status |
|---|---|---|---|
| `course_clear.ogg` | 4237.6 ms | 3237.9 ms | cut at 3240 ms (SMB3-73) |
| `victory_fanfare.ogg` | 5027.1 ms | 4024.8 ms | cut at 4030 ms (SMB3-73) |
| `player_down.ogg` | 4237.6 ms | 3229.5 ms | not cut yet; the death waits for it (SMB3-68) |
| `battle_lost.ogg` | 3831.3 ms | 2829.2 ms | not cut yet |
| `game_over.ogg` | 3819.7 ms | 2832.4 ms | not cut yet |
| `king_restored.ogg` | 7360.7 ms | 6361.6 ms | not cut yet |
| `hurry_up.ogg` | 2784.3 ms | 2784.3 ms | no silence |

Anything that waits for a jingle's end (`SoundPlayComplete`) waits through that silence. The cut is made with
`dev-toolbox/audio/trim_ogg_end.py`, without re-encoding: the Vorbis packets past the cut are dropped and the last
page's granule (the total sample count) is set to the cut. What stays is bit for bit the same audio, checked by
comparing the decodes; the part dropped from the two files peaked at -76 and -84 dBFS.

- jME's non-streamed load stops exactly at the granule. Its streaming load (`DataType.Stream`, used for music) plays
  every packet kept, up to one block further: `course_clear.ogg` streams to 3240.6 ms, `victory_fanfare.ogg` to
  4050.4 ms.
- `OggTrackLength` reads the granule, so without an audio renderer the jingles end at 3240 and 4030 ms.

### What the effect files contain (measured)

Measured on the PCM that jME's own decoder produces (the exact data handed to OpenAL), with
`dev-toolbox/audio/analyze_waveform.py`:

- **Lead-in:** every effect starts with 7-18 ms of exact digital silence, usually about 15 ms. The jump's first
  sample is at 15.4 ms, and it is at full level (-12 dBFS) within 1 ms after that.
- **Tail:** about 1 s of silence after the sound. The jump's tone ends at 549 ms of its 1683 ms.
- **A recorded pop** in `jump`, `super_jump` and `koopa_shell`: a separate 13 ms burst after the sound, 118 ms after
  the jump's tone (667-680 ms) and at 234 ms in the shell sound. It peaks at -26 dBFS: a step to about +0.05 full
  scale that decays smoothly back to zero. This is the faint click heard after the jump. It is in the recording,
  not in playback. The decoded length matches the Ogg's own sample count exactly, the file ends in exact zeros
  with no DC offset, and a lossy decoder cannot produce a burst out of a stretch of exact zeros.
- Trailing silence and the pops are cut when the effects load (see `SoundEffectTrimmer` below).
- **`power_on`** (the full P-meter) is different: 133.5 ms (5887 frames), Vorbis stereo 44 100 Hz, a steady tone at
  about -20 dBFS from the first sample to the last, with no lead-in and no tail. It is one cycle cut to loop, so
  the trimmer leaves it whole and the loop has no gap.

### The inventory flip (SMB3-111)

`SND_MAPINVENTORYFLIP` has no recording in the download, so `inventory_flip.ogg` is rendered from its data with
`dev-toolbox/audio/render_square_notes.py` (`kb/dev-toolbox.md`).

- **What the original plays** (`Sound_PlayMapSounds`, prg028). A map sound is a list of bytes on square 1: `$80-$FF`
  sets the length of the following notes in frames (the low 7 bits), `$01-$7F` is a note, written to the timer's low
  byte, with `$08` in `PAPU_CT1` (timer high bits 0) and `%10010111` in `PAPU_CTL1` (50% duty, constant volume 7), and
  `$00` ends it. `SndMap_Data_Flip` is `$85 $6A $5F $87 $47 $00`: period `$6A` for 5 frames (1045 Hz), `$5F` for 5
  (1165 Hz), `$47` for 7 (1554 Hz); 17 frames, 283 ms.
- **The check.** `SndMap_Data_Move`, `$85 $2A $8A $23 $00`, is the path move, recorded as `move_cursor.ogg`. Measured
  frame by frame, the recording is 2601 Hz for 5 frames, then 3107 Hz for 10, with 17 ms of silence before it: the
  periods `$2A` and `$23` exactly. Rendered from those notes it reads -17.05 LUFS against the recording's -17.02.
- **The file.** The flip's notes rendered with the same settings and the gain that matched the move (-16.26 dB),
  after the move's 17 ms lead-in: 330 ms, 44 100 Hz stereo, peak -17.8 dBFS. It plays on the `WORLD_MAP` channel,
  `CUTS`. The same sound will serve the inventory (B).

## `SoundPlayer`

`house.x1337.app.smb3.game.sound.SoundPlayer`, a `@Singleton` reached with `getBean(SoundPlayer.class)`.

- **Channels (SMB3-71).** Every effect plays on a `SoundChannel` (`SoundEffect.getChannel()`): one effect at a time
  per channel, and the channels sound together, with the music alongside them all. This is the original's model: it
  keeps one "current sound" per queue (`SndCur_Player`, `SndCur_Level1`, `SndCur_Level2`, `SndCur_Map`, smb3.asm:
  1326-1332), each driving its own APU channel, and a new request on a queue replaces the sound playing there and
  starts it from its beginning (prg028.asm:471-590, 725-937, 1033-1181). The channels and their effects:

  | Channel | Original queue (APU channel) | Effects |
  |---|---|---|
  | `PLAYER` | Player (square 1) | `JUMP`, `BLOCK`, `ENEMY_STOMP`, `KOOPA_SHELL`, `POWER_DOWN` (pipe and shrink), `FIREBALL`, `POWER_ON`, `SUPER_JUMP` |
  | `LEVEL_1` | Level1 (square 2) | `COIN`, `POWER_UP_BLOCK`, `VINE`, `CANNONBALL` (the P-switch "Wham!"), `CASINO_BEEP`, `POWER_UP`, `ONE_UP`, `TANOOKI`, `TAIL_WAG` |
  | `LEVEL_2` | Level2 (noise, triangle) | `BREAKING_BLOCK`, `BOWSER_FIREBALL`, `AIRSHIP_MOVEMENT`, `HAMMER_BRO_MOVEMENT`, `SKID`, `BOOMERANG` |
  | `WORLD_MAP` | Map (square 1) | `WORLD_START`, `MOVE_CURSOR`, `LEVEL_START`, `WRONG`, `N_SPADE_CLEAR`, `LEVEL_CLEAR`, `PLAYER_SPIN`, `TWIRL`, `INVENTORY_FLIP` |
  | `PAUSE` | Pause (square 1) | `PAUSE` |

  `SUPER_JUMP`, `PLAYER_SPIN`, `LEVEL_CLEAR` and `N_SPADE_CLEAR` have no clear counterpart (the closest are the
  frog hop, the map's poof and the bonus-appears sound); none of them plays in a level yet. `TWIRL` is the skid
  (`SND_LEVELSKID`), which the map plays for its slide-back; `SKID` is the same file for the level. Original sounds
  with no file: the frog hop, the shoe. The map's poof of a cleared Toad House is `TANOOKI` (`SND_LEVELPOOF`, the
  sound of a leaf or a Tanooki suit), its fortress crumble `BREAKING_BLOCK` (`SND_LEVELCRUMBLE`); both play on the map
  since SMB3-111 (`kb/world-map-runtime.md`, section 15).
- **How an effect claims its channel**, `SoundEffect.getChannelRule()`, a `SoundChannelRule`:
  - `CUTS` (all but five): stops the effect sounding on the channel and starts from its beginning, itself included.
    This includes `CASINO_BEEP`, which the time bonus asks for on every step, so every tick: in the original
    `DoTimeBonus` queues its 6-frame blip every frame (prg000.asm:611-650), the blip restarts every frame, and the
    bonus is heard as one continuous, re-attacked tone. `casino_beep.ogg` is that blip (0.101 s, 6.1 frames), and it
    restarts on every step the same way. A first cut of SMB3-71 let the beep ignore its repeats instead, to avoid a
    feared buzz; that gave one beep per clip length, about five for a whole bonus, and was heard as wrong. Before
    SMB3-71 every step started an overlapping copy, which also sounded continuous.
  - `LOCKS`: `ONE_UP` and `AIRSHIP_MOVEMENT`. Nothing else starts on the channel until it ends (prg028.asm:726-728
    for the 1-up, 1034-1038 for the airship); a request in the meantime is dropped, as the original's queue is
    cleared every frame. Asked for again, a locking effect restarts. The original ignores that too, but the lives
    payout asks for the next 1-up 48 ticks after the last, exactly the clip's trimmed 0.800 s, and the renderer may
    not have marked the node stopped yet on that tick.
  - `PLAYS_THROUGH`: `SKID` and `BOOMERANG`. Once started it plays to its end and yields to nothing, itself included:
    asked for again, or another Level 2 effect asked for, while it sounds, the request is dropped. It cuts a Level 2
    effect sounding when it starts.
    - `SKID`: the player asks for it on every skidding tick, so it is heard back to back for as long as the skid
      lasts, the last one to its end (the original's skid replaces a crumble). See "The skid" under Triggers.
    - `BOOMERANG` (SMB3-113): every boomerang in flight asks for it on every tick, so it is heard back to back while
      one flies. The original queues `SND_BOOMERANG` on Level 2 on every flight tick in which it is not already
      sounding (`SObj_Boomerang`, prg007), and the queue replaces whatever sounds there (prg028.asm:1059-1065), so a
      crumble asked for meanwhile is cut on the next tick; here it is dropped instead, which is heard the same.
      `boomerang.ogg`: 0.334 s, 48 000 Hz stereo, levelled with `audio/amplify_to_ogg.py`.
  - `WAITS_FOR_SILENCE`: `TAIL_WAG`. It starts only on a silent channel and is dropped otherwise, so not over another
    wag nor over a coin, a power-up or a 1-up (prg028.asm:890-895). The game asks for the wag on every new A press in
    the air and every B press that starts a swipe, with no timer; mashing gives one wag per clip length (the wag
    sounds 18 frames in the original; `tail_wag.ogg` trims to 0.320 s, 19.2 frames).
  - Within one tick the last effect asked for wins, unless a locking one is sounding. The original picks the lowest
    queued bit instead, which would drop the 1-up of the 100th coin (`COIN` and `ONE_UP` in the same tick).
  - A channel is silent once the node it last started is no longer `Playing`: jME's
    `ALAudioRenderer.updateInRenderThread` sets a bound buffer node back to `Stopped` when the buffer finishes, and
    `playSource` sets `Playing` at once.
- `play(SoundEffect)`: a new non-positional `AudioNode` copy of the effect's node each time (sharing its trimmed
  buffer), started with `play()` and kept as the channel's `ChannelSound`, so the next effect on the channel can stop
  it. Effects never stop the music. Until SMB3-49 each play was `playInstance()` on the effect's one node, which
  jME cannot stop: `AudioNode.stop()` only stops what `play()` started, and `ALAudioRenderer.playSourceInstance`
  never binds the node to its channel, so an instance only ends when its buffer does. Until SMB3-71 every effect
  overlapped every other, and itself, with only the tail wag ignoring its own repeats.
- `loop(SoundEffect)` / `stopLoop(SoundEffect)`: at most one loop per effect, on its own non-positional node
  (`setLooping(true)`, `play()`) that shares the loaded effect's trimmed buffer. A loop is the quietest sound on its
  channel: any effect played there stops it (`heldLoops`), and `update` starts it again from its beginning on the
  first frame the channel is silent. `loop` itself waits the same way when the channel is busy. This is the P-meter's
  ring: in the original it starts only on a silent player channel (prg028.asm:512-518) and stops on the first frame
  it is not asked for (prg028.asm:366-370), and the game asks for it every frame while the meter is full
  (prg008.asm:982-1016). So a jump, stomp, kick, bump or pipe sound silences it until that sound ends, and a coin does
  not. Both calls are no-ops when there is nothing to do (already looping, not looping, no engine), so callers can
  call one of them every tick. The loops are dropped with the effects on detach.
- `muteEffectsExcept(SoundEffect...)` / `unmuteEffects()` (SMB3-49): the mute stops every effect still sounding at
  once (the loops and every channel's effect) and, until the unmute, `play` and `loop` do nothing for every
  effect but the ones named. The music is not muted. The level completion mutes on the touch with `CASINO_BEEP` let
  through; `GameEngine.buildLevel` unmutes on every run start, and `attach` (through `detach`) on every engine.
  `PowerMeterSound` needs nothing of its own: its `loop(POWER_ON)` is simply ignored while muted. During the lives
  payout `CASINO_BEEP` and `ONE_UP` share `LEVEL_1`, so a beep asked for while a 1-up sounds is dropped.
- **Not copied:** the original's music gives up a square to the effects (square 1 while a player or map sound plays,
  square 2 while a level-1 sound plays, prg031.asm:597-601 and 719-725) and keeps its timing while silent. The music
  files are finished mixes, so the port plays the whole song under the effects. Pausing, not built yet, silences
  the player and both level channels in the original (prg028.asm:46-51).
  - The cost: a block bumped with the P-ring playing gives the bump, then the ring and the item rise together, over
    the whole song. In the original both of the song's squares fall silent for those two, so only they, the bass and
    the drums are heard; here the song's melody clashes with them.
  - **Tried and rejected (SMB3-71):** lowering the whole song while any effect sounded on `PLAYER`, `LEVEL_1` or
    `WORLD_MAP` (loops included), back to full volume once they were all silent. At 0.5 it was still too loud, and at
    0.25 the constant dipping was heard as worse than the clash, so it was taken out. Splitting the music into one file
    per voice, so the right voice could be muted, would need stems of all 32 tracks, which the project does not have.
- **Every effect is loaded when an engine attaches**, not on its first play: decoded (`AudioKey` with
  `stream = false`), trimmed by `SoundEffectTrimmer`, and wrapped in a node. All 28 take about 256 ms in a cold JVM
  at engine start. Loading on first play instead cost the first jump about 50 ms.
- **`SoundEffectTrimmer`** keeps the PCM from the first sounding sample to the last one. A sample is silent at a
  magnitude of 10 or less (about -70 dBFS). Sounding stretches closer than 20 ms are one stretch. It also drops a
  pop: a final stretch of at most 20 ms that follows at least 50 ms of silence, repeated while one is left.
  - On the real files this removes the pops in `jump`, `super_jump` and `koopa_shell` (the shell's comes 84 ms
    after its second kick, hence the 50 ms gap rule), and nothing else. The power-down's three notes, 70 ms apart,
    stay.
  - The jump went from 1683 ms to 534 ms and now starts on its first sample. Its first 2 ms are the decoder's
    -57 dB pre-echo, then full level.
  - The original `.ogg` files are untouched, and new effects are trimmed the same way.
- `play(MusicTrack)` / `stopMusic()`: one track at a time, looped unless `MusicTrack.isLooping()` is false (the seven
  jingles). `DataType.Stream` in jME means a stream with the stream cache on (`CachedOggStream`), which is seekable,
  so the loop can rewind. An uncached stream cannot loop. `getCurrentTrack()` is the track last started, until
  `stopMusic()` or the engine stops; a jingle that has played out is still returned. Without an engine it stays null.
- **The end of a jingle** is published as `SoundPlayComplete(track)` from `update(timePerFrame)`, which
  `GameEngine.simpleUpdate` calls once per frame, before the frame's ticks, on the engine thread. The jingle in
  progress is a small `PlayingJingle`:
  - `AudibleJingle` (an audio renderer): ended once its node's status is `Stopped`. The renderer sets `Playing` in
    `playSource` and `Stopped` when the stream runs out.
  - `SilentJingle` (no renderer: headless engine, OpenAL off): ended once its length has passed, counted from the
    frame times given to `update`. The length is read by `OggTrackLength` from the file itself: the granule position
    of its last Ogg page (the sample-frame count) over the sample rate in the Vorbis identification header, cached
    per file. An unreadable file counts as 0 s, so a wait on it ends at once rather than never. `hurry_up.ogg` reads
    2.784 s, `player_down.ogg` and `course_clear.ogg` 4.238 s.
  - `stopMusic()`, or playing another track, drops the jingle in progress, so a jingle cut short publishes nothing.
    A looping track never gets one.
- **Lifecycle.** `GameEngine.simpleInitApp` calls `attach(this)`, which drops anything kept for a previous engine
  and subscribes to `GameEngineStopped` to drop this engine's nodes again. Nothing is stopped on detach: the
  engine's audio renderer stops its sources when it shuts down, and the event may arrive on a thread with no audio
  context. The bus is purged on `destroy()`, so the subscription is renewed by every `attach`.
- **No audio renderer** (headless context, `settings.setAudioRenderer(null)`): `attach` logs once and every call
  is a no-op. jME 3.6.1 itself only turns audio off quietly when the OpenAL native library fails to load
  (`ALAudioRenderer.initOpenAL` catches `UnsatisfiedLinkError` and sets `audioDisabled`; later play calls are
  ignored). Any other failure to open a device is not caught there. Nothing in the port handles that case yet.

jME rules that bite:

- `AudioNode` defaults to **positional**, and a positional node refuses stereo data with
  `IllegalStateException("Only mono audio is supported for positional audio nodes")`. Every node is made
  non-positional.
- jME finds the audio renderer through a thread-local (`AudioContext`) that is set on the engine's update thread
  only. Play calls must come from gameplay code on that thread, never from Swing.
- Tests can install a mocked `AudioRenderer` with `AudioContext.setAudioRenderer(...)` on the test thread and
  verify `playSource` / `stopSource` (see `SoundPlayerTest`). Reset it to `null` after. A mocked renderer never sets
  a node's status, so a test sets `Playing` itself on the nodes it wants a mute to find sounding.

## Latency (measured)

From the jump press to the jump being heard, before (SMB3-67 first cut) and after the fixes:

| Source | Before | After | Notes |
|---|---|---|---|
| Simulation tick | 0-17 ms | 0-17 ms | The press is read on the next 60 Hz tick. The jump's sprite waits for the same tick. |
| First play of an effect | ~50 ms, once | 0 | Effects are now loaded when the engine attaches. |
| Lead-in in the file | ~15 ms | 0 | Trimmed by `SoundEffectTrimmer`. |
| OpenAL Soft output buffer | **60 ms** | **22 ms** | Set up from inside the process by `OpenAlSoftConfiguration` (below). |
| Windows audio engine and hardware | not measured | not measured | Outside what OpenAL reports. Bluetooth adds roughly 100-200 ms. |

The renderer is OpenAL Soft 1.23.0, bundled with LWJGL 3.3.2, at 48 kHz with `ALC_REFRESH` 50. That means 20 ms
mixing periods, about three of them queued.

- jME's `AudioNode.playInstance` adds nothing: it binds the buffer and calls `alSourcePlay` straight away
  (`ALAudioRenderer.playSourceInstance`). `play()` on a fresh node, which effects use since SMB3-49, does the same.
- **The OpenAL buffer can be shrunk with an OpenAL Soft config file.** With `period_size = 480` and `periods = 2`
  under `[general]`, the measured source latency drops from 60 ms to **22 ms**. `period_size = 240` measured the
  same 22 ms, which is probably the Windows shared-mode floor.
  - OpenAL Soft reads that config only from a file: the one named by the `ALSOFT_CONF` environment variable, or a
    per-user `%APPDATA%\alsoft.ini` (which would apply to every OpenAL Soft program on the machine). It reads it
    once, when the library loads.
  - Asking at runtime does not work: `alcResetDeviceSOFT` with `ALC_REFRESH` 100, 200 or 400 left the refresh at 50.
- **What the project does: `OpenAlSoftConfiguration`, entirely inside the process.** `GameEngine.start()` calls
  `apply()` just before `super.start()`, which opens the audio device.
  - It writes the two settings to a temp file (`smb3-openal-*.ini`, deleted on exit).
  - It sets `ALSOFT_CONF` to that file in the process's own environment, through `NativeEnvironment`.
  - It runs once per process. A variable already set when the JVM started is left alone, so a config of one's own
    wins.
  - No file, Maven setting or IDE setting is needed, so it works the same from the IDE, from Maven and from the fat
    jar. An earlier version used a project-root `alsoft.ini` plus the variable set by the launcher; it was dropped
    for this reason.
  - A failure is logged as a warning, and sound then plays on OpenAL's defaults.
- **Why setting the variable from inside the process works.** `System.getenv` is a copy taken when the JVM starts,
  and Java has no setter. `NativeEnvironment.set` calls the OS through the Foreign Function API instead:
  `SetEnvironmentVariableW` (kernel32) on Windows, `setenv` (libc) elsewhere.
  - The `OpenAL.dll` LWJGL ships links the C runtime statically: it imports no `ucrtbase` / `api-ms-win-crt-*`.
    Its C runtime therefore copies the process environment (`GetEnvironmentStringsW`) only when the DLL loads,
    which is after the call. LWJGL loads the DLL when jME creates the device, and the variable stays set for every
    later engine in the same process.
  - Measured on two engines started one after the other in one JVM, with no variable set outside: refresh 100 and
    22 ms device latency on both.
  - `setenv` on Linux and macOS is not tried yet.
- **Native access.** The Foreign Function calls are restricted methods: the JDK warns now and will refuse them in a
  future release unless native access is enabled. `pom.xml` adds `Enable-Native-Access: ALL-UNNAMED` to the jar
  manifest (`maven-jar-plugin`), which the Spring Boot fat jar keeps. Runs from the IDE or from tests only print
  the warning, which LWJGL's own `System::load` already triggers.
  - If the JDK ever refuses, the `IllegalCallerException` is caught by `apply()`.
- The trade-off of the small buffer is a smaller safety margin: if the mixer thread misses a 10 ms period, the sound
  crackles. The fix then is `OpenAlSoftConfiguration.PERIODS = 3`, about 32 ms.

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
| `BLOCK` | `LevelScenePlayer`, right after its collision pass | The head hits anything solid (`runtimeState.isHitCeiling()`). The reward sounds play on top. A super leaf and a P-switch have no sound of their own, so this bump is theirs. |
| `BLOCK` | `KoopaTroopaShellCapabilities.bumpOffBlocks` | A kicked shell rebounds off a wall (and so bumps any leaf out of the block it hits). |
| `BREAKING_BLOCK` | `BreakableBrickCapabilities.smashBrick` | Any brick broken. |
| `COIN` (+ `ONE_UP`) | `Coin.onCollisionWith`, `Block.onPlayerOverlap`, `Block.onCoinDispensed`, `CoinRewardMotionManager.spawnPoppedOutCoin` | Every coin. `PlayerData.addCoin()` returns true for the 100th, which also plays `ONE_UP`. The block coin plays outside the `whenCompleteAsync` callback, which runs on a pool thread. |
| `POWER_UP_BLOCK` | `RewardDispensingLevelObject.onSuperMushroomDispensed` | A mushroom (growing or 1-up, including the mushroom a leaf block gives a small player) comes out of a block. Not a leaf or a P-switch: `onSuperLeafDispensed` and `Block.onSwitchBlockDispensed` play nothing, and both are heard as the `BLOCK` bump. |
| `POWER_UP` / `TANOOKI` / `ONE_UP` | `LevelScenePlayer.onRewardConsumption` | `ONE_UP` for a 1-up mushroom, `TANOOKI` for the poof into a raccoon, `POWER_UP` otherwise (grow, points only). |
| `TANOOKI` / `POWER_DOWN` | `LevelScenePlayerRuntimeStateAware.getHurtBy` | Suit lost / shrink. |
| `POWER_DOWN` | `beginPipeEntry`, `beginPipeExit` | Into a pipe, and out of one when there is an exit to play (not for an erased pipe). |
| `CANNONBALL` | `SwitchBlock.onCollisionFromAbove` | The P-switch press ("Wham!"). |
| `CASINO_BEEP` | `LevelCompletion.stepTheTimeBonus` | Each time-bonus step. |
| `ONE_UP` | `EnemyMotionManager.postCollision`, `CoinRewardMotionManager.landPoppedOutCoin` | A kill-chain reward that carries a life. |
| `ONE_UP` | `LivesBonus.payOut` | Each life three cards pay out at the level's end (SMB3-48), the next one 48 ticks later, the 1-up sound's length. |
| `POWER_ON` (looped) | `PowerMeterSound` | Looped while the P-meter is full (the HUD's [P] flashes) and gameplay is not halted; stopped otherwise. A halt (death, pipe, suit change, blocking fade) silences it with the meter still full. It follows `PlayerPowerReached` / `PlayerPowerLost` and `GameplayHalted` / `GameplayResumed`. The card touch mutes it (SMB3-49), though the frozen meter stays full. |

**From the card touch to the level's end** (SMB3-49) only the course-clear jingle and the `CASINO_BEEP` steps are
heard, and from the lives payout on (SMB3-48) the `ONE_UP` of each life too (`muteEffectsExcept(CASINO_BEEP, ONE_UP)`):
every other effect is muted (`SoundPlayer.muteEffectsExcept`), the P ringing and the coins of the touch's
sweep included. This follows the original game as observed by the developer; dasm alone suggests the ringing would
go on over the jingle until the meter drained.

Not played: the skid (no file), the Venus Fire Trap's spit and picking up a shell (silent on
purpose), and everything belonging to features not built yet (pause, fireballs, vines, most of the map, ...). The
world map's first sounds (SMB3-107): `WorldMapPlayer` plays `MOVE_CURSOR` as a step starts and `BLOCK` for a direction
pressed where no step can be taken (the original's `SND_MAPPATHMOVE` and `SND_PLAYERBUMP`), and
`WorldMapTesterSession` plays `LEVEL_START` (`SND_MAPENTERLEVEL`) on entering a Level; see
`kb/world-map-runtime.md`, section 5. A tail strike on
a block plays no bump (only `TAIL_WAG` at the swing's start), unlike the head; so a leaf or a P-switch knocked out
by the tail is silent. Adding a bump there must not go through `Block.onTailAttack`, which the kicked shell also reaches (through
`resolveTailAttack`) after playing its own `BLOCK`.

**The P-meter events.** `LevelScenePlayerDataAware` publishes `PlayerPowerReached` when the meter steps from 6 to 7
and `PlayerPowerLost` when a full meter drains a step or is emptied as its flight ends. `GameEngine.buildLevel`
publishes `PlayerPowerLost` too when a fresh start (`LevelRunStart.FRESH`) empties a full meter
(`PlayerData.resetPowerMeter()` returns whether it was full), so a death at full power leaves no loop behind. A pipe
trip keeps the charge, and the loop resumes on the `GameplayResumed` after the exit. `GameEngine` publishes
`GameplayHalted` / `GameplayResumed` on the tick `isGameplayHalted()` changes (`announceHaltChange`, in the level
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
## Level music

`house.x1337.app.smb3.game.sound.LevelMusic` (`@Singleton`) decides what plays during a level. It runs on events
only: it is not ticked, and is not a `MotionManager`.

- **What the level wants:** `P_SWITCH` while the P-switch window is open, otherwise the scene's `backgroundMusic`,
  otherwise silence.
- **Every build.** `GameEngine.buildLevel(LevelRunStart)` ends with `levelMusic.start(levelScene, start)`, after the
  grid rebuild has closed any P-switch window. It cuts any jingle and reads the window. A fresh start (test, death
  restart, R, restart after completion) plays the wanted track from its start, or stops the music. A carried-over
  start (`LevelRunStart.isCarryOver()`, through a pipe) keeps the track when `getCurrentTrack()` already is the one
  wanted.
- **The P-switch is announced.** `SwitchBlock` publishes `PowerSwitchActivated` right after `activate()`;
  `StaticEnvironmentCollisionGrid.tick()` publishes `PowerSwitchExpired` when `PowerSwitchTimeWindow.tick()` returns
  true (the tick its count reaches 0). `reset()` publishes nothing: its two callers are the grid rebuild, after
  which `start` reads the window, and the card touch, whose jingle silences the level anyway (an event there would
  restart the scene's music for one tick before `COURSE_CLEAR` replaced it). A second press while the window is
  open does not restart the P-switch music. The window itself still counts its 512 ticks: it is a gameplay timer.
- **Jingles** stop the music and play once. Each ends on its own `SoundPlayComplete`; a track's end that is not the
  jingle in progress is ignored.
  - `PlayerTimerHurryUp`, published by `PlayerTimer.tick()` on the step that brings the time to 100 (never for a
    run starting at 100 or less, nor through `takeOff`): `HURRY_UP`, then what the level wants, from its start and in its
    faster version (see "Faster music after Hurry Up").
    `hurry_up.ogg` was trimmed to 2.784 s, where its music ends; the original carried a thump and about 2 s of
    200 Hz buzzing after 2.817 s.
  - `PlayerDeathStarted` (both kinds): `PLAYER_DOWN`, then silence until the rebuild. The death ends on its end
    (see `PlayerDeathSequence` in `dynamic-entities.md`), so the jingle is heard in full.
  - `LevelCardCollected`: `COURSE_CLEAR`, or `VICTORY_FANFARE` when the card makes three of a kind
    (`LevelCardCollected.isThreeOfAKind()`, SMB3-48), then silence. `LevelCompletion` lets the time bonus start on
    the end of whichever of the two played.
  - While a jingle plays, a P-switch change only decides what plays after it.
- `GameEngine.simpleInitApp` calls `subscribe()` once per engine, after `SoundPlayer.attach`, since the bus is
  purged on `destroy()`. `PowerMeterSound`, `PlayerDeathSequence` and the engine's `LevelCompletion` subscribe there
  too.

## Faster music after Hurry Up (SMB3-77)

**The original (dasm).** `prg026.asm` queues `MUS1_TIMEWARNING` at low time. When that song ends,
`Music_EndSegment` (`prg031.asm`) sets `Music_RestH_Off = $10` and restarts the held song (`Music2_Hold`).
`Music_GetRestTicks` reads every note length from `Music_RestH_LUT[Music_RestH_Base + Music_RestH_Off + n]`, a table
of rows with ever shorter lengths, so the offset moves the song one row down: the same notes, shorter, so a faster
tempo at the same pitch. `Music_RestH_Base` comes from each segment header (`MusSeg` in `prg028.asm`,
`Music_Set2B_Headers` and `Music_Set1_Set2A_Headers`). Only Set 2B songs and the Set 2A songs `$09` (Coin Heaven,
Sky, Warp Zone) and `$0A` (Invincibility) restart this way. `Music_RestH_Off` is cleared only by `Music_StopAll`
(the player-down jingle ending, all music stopping), so everything queued after the warning stays fast.

**The multipliers** are the ratio of a song's row to the next one, read on the long lengths (96 to 80 for `$30`):

| Base row | Multiplier | Tracks | File made at |
|---|---|---|---|
| `$00` | 16/15 (+6.667%) | `WATERWORLD`, `FORTRESS`, `AIRSHIP`, `P_SWITCH`, `COIN_HEAVEN` | 107% (168.2 s) |
| `$30` | 6/5 (+20%) | `OVERWORLD`, `ATHLETIC`, `HAMMER_BROS` | 120% (150.0 s) |
| `$40` | 10/9 (+11.111%) | `KOOPA_KIDS` (the Set 2B boss song) | 111% (162.2 s) |
| `$50` | 9/8 (+12.5%) | `UNDERGROUND` | 113% (159.3 s) |
| `$70` | 7/6 (+16.667%) | `BOWSER` | 117% (153.8 s) |
| `$80` | 3/2 (+50%) | `STAR` | 150% (120.0 s) |

The other tracks (King's room, music box, bonus game, ending, the maps, the jingles) have no faster version; the
warp zone song does in the original, but here it is a map track, so it has none.

**The files.** OpenAL can only change speed and pitch together, so the faster versions were made offline by the
developer in Audacity 4 (Sliding stretch, or the clip's pitch and speed dialog, both of which keep the pitch), from
the 180 s originals, as 44.1 kHz stereo Ogg Vorbis. Audacity rounded the speeds to whole percents, so eight files
are within 0.4% of the multiplier rather than exact (the right-hand column); remaking them with the exact figure
would close that.

**In the code.**
- `MusicTrack.isFaster()` and `getFasterPath()` (`sound/music/faster/<file>`).
- `SoundPlayer.play(track, faster)` streams the faster file when asked, the track has one and it is on the
  classpath, otherwise the normal one (logging a missing file). `getCurrentTrack()` stays the track;
  `isCurrentTrackFaster()` tells which version plays. `play(track)` is the normal version.
- `LevelMusic` is hurried from the end of `HURRY_UP` until a death, the card or a fresh build, and plays every wanted
  track with `play(wanted, hurried)`: the scene's music, the P-switch music and its return, and a carried-over
  scene's music. A carried-over build that cuts the hurry-up jingle hurries the level as well, as the original would
  restart the held song fast. The star music is not played by `LevelMusic` yet; when it is, it goes through the same
  call.
## Background music per scene

`LevelScene.backgroundMusic` / `LevelSceneRecord.backgroundMusic`, a nullable `MusicTrack`; null is no music, and
every scene saved before SMB3-68 loads as null. Both databases store the enum by name (Mongo's `PojoCodecProvider`,
Nitrite's Jackson mapper), so renaming or removing a `MusicTrack` constant breaks scenes that use it.

- Copied by `LevelSceneConverter` both ways and by `LevelSceneRecordNormalizer` (which rebuilds the record field by
  field on every save, so a field it misses is silently dropped).
- Editor: `LevelSceneEditorTab.backgroundMusic`, set by `LevelSceneEditorTabFactory.fromScene`, copied by
  `fromLevelSceneEditor` (so the tester plays an unsaved choice), cleared by `fromImport` and `resetData`.
- Save dialog: a "Background music:" row with a `BackgroundMusicComboBox` ("None", then the looping `LEVEL_SCENE`
  tracks in enum order: no jingles and no world map songs), labels from `MusicTrackCellRenderer`. A `JComboBox`
  cannot index a null item, so "None"
  shows as the selection but is not highlighted in the open list.
