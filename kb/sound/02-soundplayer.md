<!-- Sound -->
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
  (`SND_LEVELSKID`); `SKID` is the same file with the `PLAYS_THROUGH` rule, played in a level and looped for the map's
  skid back after a death (SMB3-125, `kb/world-map-runtime.md`, section 14). `TWIRL`, which
  cuts, is not played. Original sounds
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
- **The end of a jingle** is published as `SoundPlayCompleteEvent(track)` from `update(timePerFrame)`, which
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
  and subscribes to `GameEngineStoppedEvent` to drop this engine's nodes again. Nothing is stopped on detach: the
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
