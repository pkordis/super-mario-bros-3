<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### audio/render_square_notes.py

Renders a sequence of NES square-channel notes to an Ogg Vorbis file, levelled against a recording of another sound
made the same way. Written in SMB3-111 for the map's inventory flip, which the download lacks (`kb/sound.md`, "The
inventory flip"). Needs `pip install numpy soundfile`.

```
python audio/render_square_notes.py --notes 6A:5,5F:5,47:7 --out PATH.ogg `
    --reference-ogg ../src/main/resources/sound/effects/move_cursor.ogg --reference-notes 2A:5,23:10 `
    [--duty 0.5] [--force]
```

| Option | Default | Notes |
|--------|---------|-------|
| `--notes` | required | `PERIOD:FRAMES,...`: the timer period in hex, held for that many 60.0988 Hz frames |
| `--out` | required | The `.ogg` to write; refuses to overwrite without `--force` |
| `--reference-ogg` | required | A 44 100 Hz recording of a sound on the same channel, duty and volume |
| `--reference-notes` | required | That recording's notes |
| `--duty` | 0.5 | 0.125, 0.25, 0.5 or 0.75 |

- Frequency is `1789773 / (16 * (period + 1))`. Each note restarts the waveform at phase 0, as a write to `$4003` does.
- The square is band-limited (odd and even harmonics of the pulse below 14 kHz), then put through the NES output's two
  first-order high-pass filters, 90 Hz and 440 Hz, and followed by 30 ms of silence.
- The level: the reference notes are rendered and scaled until their RMS matches the recording's sounding part (from
  the first to the last sample above 5% of its peak); the output gets that gain, and the recording's lead-in. For
  `move_cursor.ogg` the gain is -16.26 dB, the lead-in 17.2 ms, and the rendered move reads -17.05 LUFS against the
  recording's -17.02, with the same frequencies frame for frame.
- Written as stereo Vorbis in 4096-frame blocks (see `amplify_to_ogg.py`).
