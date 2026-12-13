<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### audio/amplify_to_ogg.py

Amplifies a WAV to the loudness of `level_start.ogg` (-17.6 LUFS integrated, ITU-R BS.1770, hardcoded as
`TARGET_LUFS`) and writes `<same name>.ogg` (Vorbis) next to it. Needs `pip install numpy soundfile pyloudnorm`.

```
python audio/amplify_to_ogg.py PATH.wav [--force]
```

| Option | Default | Notes |
|--------|---------|-------|
| `PATH.wav` | required | Any WAV libsndfile reads |
| `--force` | off | Overwrite an existing `.ogg` |

- Loudness, not peak, is matched: `level_start.ogg` is a dense tone (peak -12.85 dBFS, -17.6 LUFS), so a WAV with
  the same peak can be 14 dB quieter to the ear. `smb3_level_in.wav` (Desktop) peaks at -12.72 dBFS but measures
  -31.73 LUFS, so it needs +14.13 dB.
- If the gain takes peaks above -3 dBFS, a tanh soft knee squashes them under a -1 dBFS ceiling (headroom for the
  Vorbis encoder's overshoot). For `smb3_level_in.wav` that is 14.5 ms of samples; the result reads -17.63 LUFS,
  peak -0.52 dBFS.
- Sample rate and channel count are kept (the project's files are 44 100 Hz stereo; jME also plays 48 000 Hz).
- The Vorbis file is written in 4096-frame blocks: libsndfile 1.2.2 crashes on one large write and leaves an empty
  4333-byte file.
- A clip shorter than the meter's 400 ms block (pyloudnorm refuses it: "Audio must have length greater than the block
  size") is measured repeated end to end until it fills a block, which keeps its own loudness; padding with silence
  would read it quieter and over-amplify it. `boomerang.wav` (Desktop, 0.33 s, 48 000 Hz stereo) measures
  -27.48 LUFS, gets +9.88 dB, and its Ogg reads -18.01 LUFS: the amplified samples hit -17.6 exactly, and Vorbis
  loses about 0.4 dB on a clip this short and quiet.
