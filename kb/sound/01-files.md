<!-- Sound -->
## Files

- `src/main/resources/sound/music/` (32 files): the songs plus the short jingles (hurry up, course clear,
  player down, ...). `MusicTrack` has one constant per file. Each constant also has a label, whether it loops, and a
  `GameContext`: the eight world map songs are `WORLD_*` constants (`WORLD_1_GRASS_LAND`, ...) in `WORLD_MAP`; the
  file names stay `grass_land.ogg` and so on. `WARP_ZONE` is in `WORLD_MAP` too since SMB3-77: it is only heard on the
  warp zone map, so the editor no longer offers it as a scene's music. Every other track is in `LEVEL_SCENE`.
- `src/main/resources/sound/music/faster/` (12 files, SMB3-77): the faster versions played once a level is hurried,
  each named like its original. `MusicTrack.isFaster()` marks the tracks that have one and `getFasterPath()` points
  into this folder. See "Faster music after Hurry Up" below.
- `src/main/resources/sound/effects/` (34 files). `SoundEffect` has one constant per file. `power_on.ogg` and
  `tail_wag.ogg` were added by the developer after SMB3-67, outside the numbered download. `twirl.ogg` is the world
  map's sound (`WORLD_MAP`); the raccoon's tail plays `tail_wag.ogg`. `skid.ogg` (SMB3-78) is a byte-for-byte copy of
  `twirl.ogg`: the twirl is the original's skid sound (see "The skid" below). `inventory_flip.ogg` (SMB3-111) is
  rendered, not recorded: see "The inventory flip" below. `font_beep.ogg` (SMB3-121), added by the developer, is the
  beep of Toad's message as it is typed (`kb/toad-house.md`, "Toad's message").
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

Anything that waits for a jingle's end (`SoundPlayCompleteEvent`) waits through that silence. The cut is made with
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
