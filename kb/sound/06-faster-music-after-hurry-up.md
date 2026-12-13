<!-- Sound -->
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
