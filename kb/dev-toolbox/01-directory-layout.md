<!-- Dev-Toolbox — Knowledge Base -->
## Directory layout

```
dev-toolbox/
├── video/          # AVI / video file utilities
├── image/          # PNG / strip / frame-sequence utilities
├── animation/      # Sprite trajectory & offset extraction
├── audio/          # Waveform analysis, lossless Ogg trimming, loudness matching, square-note rendering
├── db/             # One-off database clean-ups (pymongo)
├── emulator/       # Mesen Lua scripts that trace the original game's RAM
├── level/          # Original level export (layout + objects to PNG, auto-scroll camera timelines)
├── kb/             # Knowledge base upkeep (split large articles, rebuild kb/INDEX.md)
└── misc/           # Everything else
```

All tools are self-contained Python scripts. Each one accepts `--help` and documents
its own options. They have no shared dependencies beyond the standard library and
`Pillow` (plus `opencv-python` where noted, and `pymongo` for `db/`). Install once:

```
pip install pillow opencv-python
```

---
